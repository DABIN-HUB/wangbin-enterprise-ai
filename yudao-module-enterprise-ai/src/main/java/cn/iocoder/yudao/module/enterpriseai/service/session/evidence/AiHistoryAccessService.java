package cn.iocoder.yudao.module.enterpriseai.service.session.evidence;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.AiKnowledgeDocumentServiceImpl;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.*;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.AiSessionMessageRespVO.AccessStatus.*;

/** Current owner, content, and prompt authorization. Old snapshots are never an access grant. */
@Service
public class AiHistoryAccessService {
    @Resource private AiSessionAccess access;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.runtime.AiRoundModelGuard modelGuard;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiSessionMapper sessions;
    @Resource private AiSessionMessageSourceMapper sources;
    @Resource private AiKnowledgeDocumentServiceImpl documents;
    @Resource private AiToolMapper tools;
    @Resource private AiToolRegistry registry;

    record State(AiAccessContext actor, AiSessionDO session, AiAgentDO agent, AiSessionMessageDO message, RetrievalScope scope) {}
    record Checked(Set<DependencyRef> dependencies, List<AiEvidence> evidence, List<SourceVO> sourceViews) {}
    public record HistoryMessage(Long messageId, String role, String text) {}
    /** Constructed only by the authorized loader; checked again before durable preparation and model use. */
    public static final class AuthorizedHistory {
        private final AiEvidenceService.Round round;
        private final List<HistoryMessage> messages;
        private final Set<DependencyRef> dependencies;
        private AuthorizedHistory(AiEvidenceService.Round round, List<HistoryMessage> messages, Set<DependencyRef> dependencies) {
            this.round=round; this.messages=List.copyOf(messages); this.dependencies=Set.copyOf(dependencies);
        }
        public List<HistoryMessage> messages() { return messages; }
        public Set<DependencyRef> dependencies() { return dependencies; }
    }

    State round(AiEvidenceService.Round round, boolean lock) {
        AiAccessContext actor=access.refresh(round.actor());
        AiSessionDO hint=access.owned(actor,round.sessionId(),false);
        AiAgentDO agent=lock?access.lockAgent(actor,hint.getAgentId()):access.requireAgent(actor,hint.getAgentId());
        AiSessionDO session=access.owned(actor,round.sessionId(),lock);
        actor=access.refresh(actor);
        access.recheckAgent(actor,agent);
        if(!Objects.equals(session.getAgentId(),agent.getId()) || !Objects.equals(agent.getId(),round.agentId()) || !Objects.equals(agent.getRevision(),round.agentRevision()))
            throw exception(SESSION_REVISION_CONFLICT);
        AiSessionMessageDO message=lock?messages.findMessage(session,round.messageId()):messages.readMessage(session,round.messageId());
        if(message==null || !ASSISTANT.equals(message.getRole()) || !Objects.equals(message.getStatus(),GENERATING)
                || !Objects.equals(round.requestId(),message.getRequestId()) || !Objects.equals(round.agentRevision(),message.getAgentRevision())
                || !Objects.equals(round.workerToken(),message.getWorkerToken()) || message.getLeaseUntil()==null || message.getRunDeadline()==null
                || !messages.liveWorker(message)
                || message.getParentMessageId()==null || message.getAcceptedRetrievalScope()==null) throw exception(SESSION_REVISION_CONFLICT);
        modelGuard.verify(actor,agent,message);
        AiSessionMessageDO parent=messages.readMessage(session,message.getParentMessageId());
        if(parent==null || !USER.equals(parent.getRole()) || !Objects.equals(parent.getStatus(),COMPLETED)
                || parent.getId()>=message.getId()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        check(actor,session,agent,parent,null); // exact current question, never trust a malformed persisted user row
        RetrievalScope scope=scope(session,message);
        if(!scope.knowledges().isEmpty()) policy.recheckRetrievalScope(actor,scope);
        return new State(actor,session,agent,message,scope);
    }
    /** Internal T22 projection; the lock variant may only be used in the established short write transaction. */
    public record PlanningRound(AiAccessContext actor, AiAgentDO agent, AiSessionMessageDO message,
                                RetrievalScope scope, String question, boolean hasPriorTurns) {}

    public PlanningRound planningRound(AiEvidenceService.Round round, boolean lock) {
        State state = round(round, lock);
        var parent = messages.readMessage(state.session(), state.message().getParentMessageId());
        check(state.actor(), state.session(), state.agent(), parent, null);
        if (!USER.equals(parent.getRole())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        boolean prior = messages.selectOne(messages.inSession(state.session()).select("id")
                .eq("role", USER).lt("id", parent.getId()).orderByDesc("id").last("LIMIT 1")) != null;
        return new PlanningRound(state.actor(), state.agent(), state.message(), state.scope(),
                parent.getParts().getFirst().text(), prior);
    }

    private static RetrievalScope scope(AiSessionDO session,AiSessionMessageDO message) {
        if(message.getAcceptedRetrievalScope()==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        RetrievalScope scope=message.getAcceptedRetrievalScope().toScope();
        if(!Objects.equals(scope.tenantId(),session.getTenantId()) || !Objects.equals(scope.userId(),session.getUserId())
                || !Objects.equals(scope.agentId(),session.getAgentId()) || !Objects.equals(scope.agentRevision(),message.getAgentRevision())
                || scope.knowledges().size()>100 || scope.knowledges().values().stream().mapToLong(k->k.documents().size()).sum()>4096)
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return scope;
    }
    static Set<DependencyRef> known(AiSessionMessageDO message) {
        if(!Objects.equals(message.getEvidenceVersion(),AiEvidenceService.VERSION) || message.getDependencyRefs()==null
                || message.getDependencyRefs().size()>AiEvidenceService.MAX_DEPENDENCIES) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        Set<DependencyRef> result=Set.copyOf(message.getDependencyRefs());
        if(result.size()!=message.getDependencyRefs().size()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return result;
    }
    static RetrievalScope.DocumentScope accepted(RetrievalScope scope,DependencyRef dep) {
        var library=scope==null?null:scope.knowledges().get(dep.resourceId());
        var doc=library==null?null:library.documents().get(dep.documentId());
        if(doc==null || !Objects.equals(doc.version(),dep.version())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return doc;
    }
    private void tool(AiAccessContext actor,AiSessionDO session,AiAgentDO agent,AiSessionMessageDO message,DependencyRef dep,boolean prompt) {
        var definition=registry.find(dep.toolCode());
        if(definition==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        AiToolDO row=tools.selectOne(new QueryWrapper<AiToolDO>().eq("tenant_id",actor.getTenantId()).eq("name",dep.toolCode()));
        if(row==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        AiToolDO authorized=prompt?policy.requireBoundTool(actor,agent.getId(),row.getId()):policy.requireTool(actor,row.getId());
        if(!Objects.equals(authorized.getName(),dep.toolCode())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var context=new AiToolExecutionContext(actor,agent.getId(),session.getId(),message.getId(),agent.getRevision(),
                Instant.now().plusMillis(definition.maxTimeoutMs()),()->false);
        if(!definition.implementation().canUse(context) || context.stopped()
                || !definition.implementation().canReadDependency(context,dep) || context.stopped()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
    }
    /** Validate the entire set, not merely the sources used in citations. For prompt use the exact accepted scope. */
    Map<DependencyRef,AiKnowledgeDocumentServiceImpl.EvidenceDocument> checkDependencies(AiAccessContext actor,AiSessionDO session,
            AiAgentDO agent,AiSessionMessageDO message,Set<DependencyRef> deps,RetrievalScope origin,RetrievalScope promptScope) {
        if(deps.size()>AiEvidenceService.MAX_DEPENDENCIES) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        Map<DependencyRef,AiKnowledgeDocumentServiceImpl.EvidenceDocument> checked=new HashMap<>();
        for(DependencyRef dep:deps) {
            if(dep.kind()==DependencyRef.Kind.KNOWLEDGE) {
                var prior=accepted(origin,dep); var library=origin.knowledges().get(dep.resourceId());
                var current=documents.evidenceDocument(actor,dep.resourceId(),dep.documentId(),dep.version());
                if(!Objects.equals(library.configId(),current.configId()) || !Objects.equals(library.remoteDatasetId(),current.datasetId())
                        || current.version().equals(dep.version()) && !Objects.equals(prior.remoteDocumentId(),current.remoteDocumentId()))
                    throw exception(EVIDENCE_DEPENDENCY_INVALID);
                if(promptScope!=null) {
                    var target=accepted(promptScope,dep); var targetLib=promptScope.knowledges().get(dep.resourceId());
                    if(!Objects.equals(dep.version(),current.version()) || !Objects.equals(target.revision(),current.revision())
                            || !Objects.equals(prior.remoteDocumentId(),target.remoteDocumentId())
                            || !Objects.equals(target.remoteDocumentId(),current.remoteDocumentId())
                            || !Objects.equals(targetLib.configId(),current.configId()) || !Objects.equals(targetLib.remoteDatasetId(),current.datasetId()))
                        throw exception(EVIDENCE_DEPENDENCY_INVALID);
                }
                checked.put(dep,current);
            } else if(dep.kind()==DependencyRef.Kind.TOOL) tool(actor,session,agent,message,dep,promptScope!=null);
            else throw exception(EVIDENCE_DEPENDENCY_INVALID);
        }
        return checked;
    }
    Checked check(AiAccessContext actor,AiSessionDO session,AiAgentDO agent,AiSessionMessageDO row,RetrievalScope promptScope) {
        if(row==null || !Objects.equals(row.getTenantId(),session.getTenantId()) || !Objects.equals(row.getSessionId(),session.getId())
                || row.getStatus()==null || row.getStatus()<GENERATING || row.getStatus()>STOPPED || row.getParts()==null)
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        Set<DependencyRef> deps=known(row);
        List<AiEvidence> evidence=readEvidence(session,row,deps);
        if(USER.equals(row.getRole())) {
            if(!deps.isEmpty() || !evidence.isEmpty() || !Objects.equals(row.getStatus(),COMPLETED) || row.getParentMessageId()!=null
                    || row.getParts().size()!=1 || !"text".equals(row.getParts().getFirst().partType())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            return new Checked(deps,evidence,List.of());
        }
        if(!ASSISTANT.equals(row.getRole()) || row.getParentMessageId()==null || row.getAttemptNo()==null || row.getAttemptNo()<1)
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var status=checkDependencies(actor,session,agent,row,deps,scope(session,row),promptScope);
        List<SourceVO> views=evidence.stream().map(e->project(e,status)).toList();
        return new Checked(deps,evidence,views);
    }
    List<AiEvidence> readEvidence(AiSessionDO session,AiSessionMessageDO row,Set<DependencyRef> deps) {
        List<AiEvidence> result=new ArrayList<>(); Set<Object> keys=new HashSet<>(); int chars=0;
        for(var source:sources.forMessage(session,row.getId())) {
            if(!Objects.equals(source.getSessionId(),session.getId()) || !Objects.equals(source.getTenantId(),session.getTenantId())
                    || !Objects.equals(source.getRefNo(),result.size()+1) || source.getDependencyRefs()==null
                    || source.getDependencyRefs().size()>AiEvidenceService.MAX_DEPENDENCIES) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            Set<DependencyRef> sourceDeps=Set.copyOf(source.getDependencyRefs());
            if(sourceDeps.size()!=source.getDependencyRefs().size() || !deps.containsAll(sourceDeps)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            var e=AiEvidenceService.validated(new AiEvidence(source.getSourceType(),source.getRefNo(),source.getKnowledgeId(),source.getDocumentId(),
                    source.getDocumentVersion(),source.getRemoteChunkId(),source.getToolCode(),source.getTitle(),source.getExcerpt(),source.getScore(),source.getLocation(),sourceDeps));
            if(!keys.add(AiEvidenceService.key(e)) || result.size()>=AiEvidenceService.MAX_SOURCES
                    || (chars+=e.excerpt().length())>AiEvidenceService.MAX_CHARS) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            result.add(e);
        }
        return List.copyOf(result);
    }
    private static SourceVO project(AiEvidence e,Map<DependencyRef,AiKnowledgeDocumentServiceImpl.EvidenceDocument> status) {
        var location=e.location()==null?null:new SourceVO.Location(e.location().path("page").asInt());
        if(e.sourceType()==AiEvidence.SourceType.TOOL) return new SourceVO(e.refNo(),e.sourceType(),null,null,null,e.title(),e.excerpt(),
                e.score(),location,false,false,SourceVO.VersionStatus.NOT_APPLICABLE);
        var current=status.get(new DependencyRef(DependencyRef.Kind.KNOWLEDGE,e.knowledgeId(),e.documentId(),e.documentVersion(),null));
        if(current==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        boolean same=Objects.equals(e.documentVersion(),current.version());
        return new SourceVO(e.refNo(),e.sourceType(),e.knowledgeId(),e.documentId(),e.documentVersion(),e.title(),e.excerpt(),e.score(),location,
                same && current.canReadSource(),same && current.canDownload(),same?SourceVO.VersionStatus.CURRENT:SourceVO.VersionStatus.HISTORICAL);
    }
    private Checked readCurrent(AiAccessContext actor,AiSessionDO session,AiSessionMessageDO row) {
        actor=access.refresh(actor); AiSessionDO current=access.owned(actor,session.getId(),false);
        if(!Objects.equals(current.getAgentId(),session.getAgentId())) throw exception(MESSAGE_ACCESS_RESTRICTED);
        var agent=access.requireAgent(actor,current.getAgentId());
        var latest=messages.readMessage(current,row.getId());
        if(!Objects.equals(row,latest)) throw exception(MESSAGE_ACCESS_RESTRICTED);
        RetrievalScope prompt = null;
        if (Objects.equals(latest.getStatus(),GENERATING)) {
            if (!ASSISTANT.equals(latest.getRole()) || latest.getWorkerToken()==null
                    || !Objects.equals(latest.getAgentRevision(),agent.getRevision()) || !messages.liveWorker(latest))
                throw exception(MESSAGE_ACCESS_RESTRICTED);
            modelGuard.verify(actor,agent,latest);
            prompt=scope(current,latest);
            if (!prompt.knowledges().isEmpty()) policy.recheckRetrievalScope(actor,prompt);
        }
        return check(actor,current,agent,latest,prompt);
    }
    /** Feedback-only proof for the actual operator. It never grants body/history access or adopts the author's identity. */
    public boolean canReadFeedbackComment(AiAccessContext actor, Long sessionId, Long ownerId, Long agentId, Long messageId) {
        try {
            var before = feedbackProof(actor, sessionId, ownerId, agentId, messageId);
            return before.equals(feedbackProof(actor, sessionId, ownerId, agentId, messageId));
        } catch (RuntimeException ex) { return false; }
    }

    private record FeedbackProof(Long agentRevision, Long sessionRevision, Set<DependencyRef> deps,
                                 RetrievalScope origin, List<AiEvidence> evidence) {}

    private FeedbackProof feedbackProof(AiAccessContext actor, Long sessionId, Long ownerId, Long agentId, Long messageId) {
        // The operational service separately establishes feedback:query and management scope.
        // Require real Agent USE as this login, not session ownership or the original author's rights.
        var agent = access.requireAgent(actor, agentId);
        access.requireModel(actor, agent);
        var session = sessions.selectOne(new QueryWrapper<AiSessionDO>().select("id", "tenant_id", "agent_id", "user_id", "revision")
                .eq("tenant_id", actor.getTenantId()).eq("id", sessionId).eq("user_id", ownerId).eq("agent_id", agentId));
        if (session == null) throw exception(MESSAGE_ACCESS_RESTRICTED);
        var row = messages.selectOne(messages.inSession(session).select("id", "tenant_id", "session_id", "role", "status",
                "parent_message_id", "attempt_no", "agent_revision", "accepted_retrieval_scope", "dependency_refs", "evidence_version")
                .eq("id", messageId).eq("role", ASSISTANT).eq("status", COMPLETED));
        if (row == null || row.getParentMessageId() == null || row.getParentMessageId() >= row.getId()
                || row.getAttemptNo() == null || row.getAttemptNo() < 1
                || messages.selectCount(messages.inSession(session).eq("id", row.getParentMessageId())
                        .eq("role", USER).eq("status", COMPLETED)) != 1L) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var deps = known(row);
        // Tool providers require a real business/round context; never construct one from another user's attempt.
        if (deps.stream().anyMatch(dep -> dep.kind() != DependencyRef.Kind.KNOWLEDGE)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var origin = scope(session, row);
        var evidence = readEvidence(session, row, deps);
        if (evidence.stream().anyMatch(e -> e.sourceType() != AiEvidence.SourceType.KNOWLEDGE)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        // Use the original exact version/revision only as evidence, not as the operator's authorization grant.
        checkDependencies(actor, session, agent, row, deps, origin, origin);
        return new FeedbackProof(agent.getRevision(), session.getRevision(), deps, origin, evidence);
    }

    public boolean canReadMessage(AiAccessContext actor,AiSessionDO session,AiSessionMessageDO row) {
        try { var a=readCurrent(actor,session,row); return a.equals(readCurrent(actor,session,row)); }
        catch(RuntimeException ex) { return false; }
    }
    public List<SourceVO> listSources(AiAccessContext initial,Long messageId) {
        var actor=access.refresh(initial);
        if(messageId==null || messageId<=0) throw exception(MESSAGE_ACCESS_RESTRICTED);
        var hint=messages.sessionHint(actor.getTenantId(),messageId);
        if(hint==null) throw exception(MESSAGE_ACCESS_RESTRICTED);
        try {
            var session=access.owned(actor,hint.getSessionId(),false); var row=messages.readMessage(session,messageId);
            if(row==null) throw exception(MESSAGE_ACCESS_RESTRICTED);
            Checked before=readCurrent(actor,session,row), after=readCurrent(actor,session,row);
            if(!before.equals(after)) throw exception(MESSAGE_ACCESS_RESTRICTED);
            return after.sourceViews();
        } catch(RuntimeException ex) { throw exception(MESSAGE_ACCESS_RESTRICTED); }
    }
    public List<SourceVO> listSources(Long messageId) { return listSources(access.authorize(),messageId); }
    public PageResult<AiSessionMessageRespVO> myList(Long sessionId,int pageNo,int pageSize) {
        if(pageNo<1 || pageSize<1 || pageSize>50) throw exception(MESSAGE_CONFIG_INVALID);
        var actor=access.authorize(); var session=access.owned(actor,sessionId,false);
        PageParam param=new PageParam(); param.setPageNo(pageNo); param.setPageSize(pageSize);
        var page=messages.selectPage(param,messages.inSession(session).select("id", "session_id", "role", "status",
                "parent_message_id", "attempt_no", "active_answer", "create_time").orderByDesc("id"));
        List<AiSessionMessageRespVO> result=new ArrayList<>();
        for(var hint:page.getList()) result.add(projectCurrent(actor,session,hint));
        // Recheck positive decisions after the entire page has been read. Never retain multiple full accepted scopes.
        actor=access.refresh(actor); access.owned(actor,sessionId,false);
        for(int i=0;i<result.size();i++) if(result.get(i).accessStatus()==AVAILABLE) {
            var current=projectCurrent(actor,session,page.getList().get(i));
            if(!current.equals(result.get(i))) result.set(i,view(page.getList().get(i),false));
        }
        actor=access.refresh(actor); var owned=access.owned(actor,sessionId,false);
        if(!Objects.equals(owned.getAgentId(),session.getAgentId()) || access.visibleAgent(actor,owned.getAgentId())==null)
            return new PageResult<>(page.getList().stream().map(row->view(row,false)).toList(),page.getTotal());
        return new PageResult<>(List.copyOf(result),page.getTotal());
    }
    private AiSessionMessageRespVO projectCurrent(AiAccessContext actor,AiSessionDO session,AiSessionMessageDO hint) {
        if(access.visibleAgent(actor,session.getAgentId())==null) return view(hint,false);
        try {
            var row=messages.readMessage(session,hint.getId());
            return row!=null && canReadMessage(actor,session,row)?view(row,true):view(hint,false);
        } catch(RuntimeException ex) { return view(hint,false); }
    }
    private static AiSessionMessageRespVO view(AiSessionMessageDO row,boolean visible) {
        return new AiSessionMessageRespVO(row.getId(),row.getSessionId(),row.getRole(),row.getStatus(),row.getParentMessageId(),row.getAttemptNo(),
                row.getActiveAnswer(),row.getCreateTime(),visible?AVAILABLE:RESTRICTED,visible?List.copyOf(row.getParts()):null,null);
    }
    private static HistoryMessage text(AiSessionMessageDO row) {
        StringJoiner joined=new StringJoiner("\n");
        int chars=0;
        for(var part:row.getParts()) if("text".equals(part.partType())) {
            if((chars=Math.addExact(chars,Math.addExact(part.text().length(),1)))>131072) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            joined.add(part.text());
        }
        String text=joined.toString();
        if(text.isBlank()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return new HistoryMessage(row.getId(),row.getRole(),text);
    }
    private record Pair(HistoryMessage user,HistoryMessage answer,Set<DependencyRef> dependencies) {}
    private Pair pair(State state,Long parent,Long expectedAnswer) {
        if(parent==null || parent>=state.message().getParentMessageId()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var active=messages.activeForParent(state.session(),parent);
        if(active.size()!=1 || !Objects.equals(active.getFirst().getId(),expectedAnswer)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var answer=active.getFirst(); var user=messages.readMessage(state.session(),parent);
        if(user==null || !USER.equals(user.getRole()) || user.getId()>=answer.getId()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var deps=new LinkedHashSet<>(check(state.actor(),state.session(),state.agent(),user,state.scope()).dependencies());
        deps.addAll(check(state.actor(),state.session(),state.agent(),answer,state.scope()).dependencies());
        return new Pair(text(user),text(answer),Set.copyOf(deps));
    }
    private static int cost(HistoryMessage message) { return Math.addExact(16,message.text().getBytes(StandardCharsets.UTF_8).length); }
    public AuthorizedHistory loadAuthorizedHistory(AiEvidenceService.Round round,int maxMessages,int tokenBudget) {
        State state=round(round,false);
        int max=Math.min(Math.min(maxMessages,200),state.agent().getContextMaxMessages()==null?20:state.agent().getContextMaxMessages());
        int budget=Math.min(Math.min(tokenBudget,131072),state.agent().getContextTokenBudget()==null?131072:state.agent().getContextTokenBudget());
        if(max<0 || budget<0) throw exception(MESSAGE_CONFIG_INVALID);
        List<Pair> selected=new ArrayList<>(); Set<DependencyRef> deps=new LinkedHashSet<>();
        if(max>=2 && budget>0) for(var candidate:messages.recentActive(state.session(),state.message().getParentMessageId())) {
            if(selected.size()*2+2>max) break;
            try {
                Pair pair=pair(state,candidate.getParentMessageId(),candidate.getId());
                int size=Math.addExact(cost(pair.user()),cost(pair.answer()));
                Set<DependencyRef> union=new LinkedHashSet<>(deps); union.addAll(pair.dependencies());
                if(size>budget || union.size()>AiEvidenceService.MAX_DEPENDENCIES) break;
                budget-=size; deps=union; selected.add(pair);
            } catch(RuntimeException ex) { /* A restricted or invalid round is omitted as a whole, never replaced with an old attempt. */ }
        }
        Collections.reverse(selected);
        List<HistoryMessage> history=new ArrayList<>(); for(Pair pair:selected) { history.add(pair.user()); history.add(pair.answer()); }
        var result=new AuthorizedHistory(round,history,deps); recheckHistory(round,result); return result;
    }
    void recheckHistory(AiEvidenceService.Round round,AuthorizedHistory history) {
        if(history==null || !round.sameRound(history.round)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        State state=round(round,false); Set<DependencyRef> deps=new LinkedHashSet<>();
        for(int i=0;i<history.messages.size();i+=2) {
            var user=history.messages.get(i); var answer=history.messages.get(i+1);
            Pair checked=pair(state,user.messageId(),answer.messageId());
            if(!checked.user().equals(user) || !checked.answer().equals(answer)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            deps.addAll(checked.dependencies());
        }
        if(!deps.equals(history.dependencies)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
    }
}
