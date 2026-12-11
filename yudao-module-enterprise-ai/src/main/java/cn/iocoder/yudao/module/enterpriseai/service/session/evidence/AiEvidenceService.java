package cn.iocoder.yudao.module.enterpriseai.service.session.evidence;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionAccess;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

/** Durable pre-delivery gate. No public writes; callers supply actual verified retrieval/tool results and authorized history. */
@Service
public class AiEvidenceService {
    public static final int VERSION=1, MAX_SOURCES=100, MAX_DEPENDENCIES=1024, MAX_CHARS=32768;
    @Resource private AiSessionAccess access;
    @Resource private AiHistoryAccessService history;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiSessionMessageSourceMapper sources;

    public record Round(AiAccessContext actor,Long agentId,Long sessionId,Long messageId,String requestId,Long agentRevision,String workerToken) {
        public Round {
            if(actor==null || agentId==null || agentId<=0 || sessionId==null || sessionId<=0 || messageId==null || messageId<=0 || requestId==null
                    || workerToken==null || workerToken.isBlank() || requestId.isBlank() || requestId.length()>64 || agentRevision==null || agentRevision<0)
                throw exception(EVIDENCE_DEPENDENCY_INVALID);
        }
        boolean sameRound(Round other) {
            return other!=null && Objects.equals(actor.getTenantId(),other.actor.getTenantId())
                    && Objects.equals(actor.getUserId(),other.actor.getUserId()) && agentId.equals(other.agentId) && sessionId.equals(other.sessionId)
                    && messageId.equals(other.messageId) && requestId.equals(other.requestId) && agentRevision.equals(other.agentRevision) && workerToken.equals(other.workerToken);
        }
    }
    /** Explicit known-empty initialization, never infer it from missing source rows. */
    public void initialize(Round round) { append(round,true,null,state->List.of()); }
    /** Register all text history dependencies before any planning/generation model sees that history. */
    public void prepare(Round round,AiHistoryAccessService.AuthorizedHistory authorized) {
        if(authorized==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        append(round,true,authorized,state->List.of());
    }
    public List<AiEvidence> appendKnowledge(Round round,RetrievalResult result) {
        if(result==null || result.hits().size()>MAX_SOURCES || !result.hits().isEmpty()
                && result.status()!=RetrievalResult.Status.SUCCESS && result.status()!=RetrievalResult.Status.PARTIAL)
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return append(round,false,null,state->{
            for(KnowledgeHit hit:result.hits()) {
                var library=state.scope().knowledges().get(hit.knowledgeId());
                var doc=library==null?null:library.documents().get(hit.documentId());
                if(doc==null || !Objects.equals(library.configId(),hit.configId()) || !Objects.equals(doc.remoteDocumentId(),hit.remoteDocumentId())
                        || !Objects.equals(doc.version(),hit.documentVersion()) || !Objects.equals(doc.revision(),hit.documentRevision())
                        || !Objects.equals(doc.name(),hit.documentName()) || !Objects.equals(library.name(),hit.knowledgeName()))
                    throw exception(EVIDENCE_DEPENDENCY_INVALID);
            }
            return result.evidence();
        });
    }
    /** Only called after the reviewed Java tool provider verifies the actual result and resource predicate. */
    public List<AiEvidence> appendTool(Round round,AiToolResult verified) {
        if(verified==null || verified.evidenceRefs().isEmpty() || verified.status()!=AiToolResult.Status.SUCCESS
                && verified.status()!=AiToolResult.Status.PARTIAL || verified.evidenceRefs().stream().anyMatch(e->e.sourceType()!=AiEvidence.SourceType.TOOL))
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        return append(round,false,null,state->verified.evidenceRefs());
    }
    private List<AiEvidence> append(Round round,boolean initialize,AiHistoryAccessService.AuthorizedHistory authorized,
                                    Function<AiHistoryAccessService.State,List<AiEvidence>> inputs) {
        if(round==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        List<AiEvidence> registered=access.transaction(()->{
            var state=history.round(round,true); var message=state.message();
            Set<DependencyRef> deps=new LinkedHashSet<>(); List<AiEvidence> prior;
            if(message.getEvidenceVersion()==null && message.getDependencyRefs()==null) {
                if(!initialize || !sources.forMessage(state.session(),message.getId()).isEmpty()
                        || message.getParts()==null || !message.getParts().isEmpty()) throw exception(EVIDENCE_DEPENDENCY_INVALID);
                prior=List.of();
            } else {
                var existing=history.check(state.actor(),state.session(),state.agent(),message,state.scope());
                deps.addAll(existing.dependencies()); prior=existing.evidence();
            }
            if(authorized!=null) { history.recheckHistory(round,authorized); deps.addAll(authorized.dependencies()); }
            List<AiEvidence> batch=List.copyOf(inputs.apply(state));
            if(batch.size()>MAX_SOURCES) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            Map<Object,AiEvidence> all=new LinkedHashMap<>();
            int chars=0; for(AiEvidence e:prior) { all.put(key(e),e); chars+=e.excerpt().length(); }
            List<AiEvidence> added=new ArrayList<>(), returned=new ArrayList<>();
            Set<Object> returnedKeys=new HashSet<>();
            for(AiEvidence raw:batch) {
                AiEvidence e=validated(raw); Object key=key(e); AiEvidence old=all.get(key);
                if(old==null) {
                    if(all.size()>=MAX_SOURCES || (chars+=e.excerpt().length())>MAX_CHARS) throw exception(EVIDENCE_DEPENDENCY_INVALID);
                    old=number(e,all.size()+1); all.put(key,old); added.add(old);
                } else if(!old.dependencies().equals(e.dependencies())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
                // Duplicate knowledge hit uses original immutable snapshot, even if a subsequent excerpt differs.
                deps.addAll(old.dependencies());
                if(returnedKeys.add(key)) returned.add(old);
            }
            if(deps.size()>MAX_DEPENDENCIES) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            history.checkDependencies(state.actor(),state.session(),state.agent(),message,deps,state.scope(),state.scope());
            for(AiEvidence e:added) {
                var row=source(state.session(),message,e);
                if(sources.insert(row)!=1 || row.getId()==null) throw exception(EVIDENCE_DEPENDENCY_INVALID);
            }
            if(!Objects.equals(message.getEvidenceVersion(),VERSION) || !AiHistoryAccessService.known(message).equals(deps)) {
                if(messages.update(null,messages.workerExact(message).set("evidence_version",VERSION)
                        .set("dependency_refs",JsonUtils.toJsonString(deps)).set("updater",state.actor().getUserId().toString()))!=1)
                    throw exception(EVIDENCE_DEPENDENCY_INVALID);
            }
            // Clear first-level cache, read exact durable rows before commit, verify complete union & all current gates.
            var persisted=history.round(round,false);
            var checked=history.check(persisted.actor(),persisted.session(),persisted.agent(),persisted.message(),persisted.scope());
            if(!checked.dependencies().equals(deps) || !checked.evidence().equals(List.copyOf(all.values())))
                throw exception(EVIDENCE_DEPENDENCY_INVALID);
            if(authorized!=null) history.recheckHistory(round,authorized);
            return List.copyOf(returned);
        });
        var checked=checkedRound(round);
        if(!checked.evidence().containsAll(registered)) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        if(authorized!=null) history.recheckHistory(round,authorized);
        return registered;
    }
    private AiHistoryAccessService.Checked checkedRound(Round round) {
        var state=history.round(round,false);
        return history.check(state.actor(),state.session(),state.agent(),state.message(),state.scope());
    }
    /** Called immediately before every model input/output or completed transition while still generating.
     * Terminal history/replay uses AiHistoryAccessService's separate current-read authorization.
     */
    public void recheckDependencies(Round round) { recheckDependencies(round,null); }
    public void recheckDependencies(Round round,RetrievalScope expectedScope) {
        var first=history.round(round,false);
        if(expectedScope!=null && !expectedScope.equals(first.scope())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var a=history.check(first.actor(),first.session(),first.agent(),first.message(),first.scope());
        var second=history.round(round,false);
        if(!first.scope().equals(second.scope()) || !a.equals(history.check(second.actor(),second.session(),second.agent(),second.message(),second.scope())))
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
    }
    public void recheckHistory(Round round,AiHistoryAccessService.AuthorizedHistory authorized) {
        history.recheckHistory(round,authorized);
        if(!checkedRound(round).dependencies().containsAll(authorized.dependencies())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
    }
    static AiEvidence validated(AiEvidence e) {
        if(e==null || e.title().isBlank() || e.title().length()>255 || e.excerpt().isBlank() || e.excerpt().length()>2000
                || e.excerpt().getBytes(StandardCharsets.UTF_8).length>65535 || e.dependencies().size()>MAX_DEPENDENCIES
                || !validText(e.title()) || !validText(e.excerpt())) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        if(e.sourceType()==AiEvidence.SourceType.KNOWLEDGE) {
            if(e.toolCode()!=null || e.remoteChunkId()==null || !e.remoteChunkId().matches("[A-Za-z0-9_-]{1,128}")
                    || e.dependencies().size()!=1) throw exception(EVIDENCE_DEPENDENCY_INVALID);
        } else if(e.knowledgeId()!=null || e.documentId()!=null || e.documentVersion()!=null || e.remoteChunkId()!=null
                || e.dependencies().stream().anyMatch(d->d.kind()!=DependencyRef.Kind.TOOL || !e.toolCode().equals(d.toolCode())))
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        var location=e.location();
        if(location!=null && (!location.isObject() || location.size()!=1 || !location.path("page").isIntegralNumber()
                || !location.path("page").canConvertToLong() || location.path("page").asLong()<1 || location.path("page").asLong()>Integer.MAX_VALUE))
            throw exception(EVIDENCE_DEPENDENCY_INVALID);
        BigDecimal score=e.score();
        if(score!=null) {
            if(score.precision()>32 || Math.abs((long)score.scale())>32 || score.abs().compareTo(new BigDecimal("9999.999999"))>0)
                throw exception(EVIDENCE_DEPENDENCY_INVALID);
            score=score.setScale(6,RoundingMode.HALF_UP);
        }
        return new AiEvidence(e.sourceType(),e.refNo(),e.knowledgeId(),e.documentId(),e.documentVersion(),e.remoteChunkId(),e.toolCode(),
                e.title(),e.excerpt(),score,location,e.dependencies());
    }
    private static boolean validText(String text) {
        return text.codePoints().noneMatch(c->c>=Character.MIN_SURROGATE && c<=Character.MAX_SURROGATE
                || Character.isISOControl(c) && c!='\n' && c!='\r' && c!='\t');
    }
    private record KnowledgeKey(Long knowledge,Long document,Integer version,String chunk) {}
    private record ToolKey(String tool,Set<DependencyRef> dependencies,String title,String excerpt,Integer page) {}
    static Object key(AiEvidence e) {
        return e.sourceType()==AiEvidence.SourceType.KNOWLEDGE?new KnowledgeKey(e.knowledgeId(),e.documentId(),e.documentVersion(),e.remoteChunkId())
                :new ToolKey(e.toolCode(),e.dependencies(),e.title(),e.excerpt(),e.location()==null?null:e.location().path("page").asInt());
    }
    private static AiEvidence number(AiEvidence e,int ref) {
        return new AiEvidence(e.sourceType(),ref,e.knowledgeId(),e.documentId(),e.documentVersion(),e.remoteChunkId(),e.toolCode(),
                e.title(),e.excerpt(),e.score(),e.location(),e.dependencies());
    }
    private static AiSessionMessageSourceDO source(AiSessionDO session,AiSessionMessageDO message,AiEvidence e) {
        var row=new AiSessionMessageSourceDO(); row.setTenantId(session.getTenantId()); row.setSessionId(session.getId()); row.setMessageId(message.getId());
        row.setRefNo(e.refNo()); row.setSourceType(e.sourceType()); row.setKnowledgeId(e.knowledgeId()); row.setDocumentId(e.documentId());
        row.setDocumentVersion(e.documentVersion()); row.setRemoteChunkId(e.remoteChunkId()); row.setToolCode(e.toolCode()); row.setTitle(e.title());
        row.setExcerpt(e.excerpt()); row.setScore(e.score()); row.setLocation(e.location()); row.setDependencyRefs(List.copyOf(e.dependencies()));
        row.setCreator(session.getUserId().toString()); return row;
    }
}
