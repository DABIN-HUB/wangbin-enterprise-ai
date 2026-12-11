package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.KNOWLEDGE_RETRIEVE;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;

@Service("enterpriseAiSessionMessageService")
@Validated
public class AiSessionMessageServiceImpl implements AiSessionMessageService {
    private static final String SEND = "SEND", REGENERATE = "REGENERATE";
    private static final int EVIDENCE_VERSION = 1, MAX_SCOPE_BYTES = 8 * 1024 * 1024;
    @Resource private AiSessionAccess access;
    @Resource private AiRequestLogMapper logs;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.runtime.AiRoundModelGuard modelGuard;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiSessionMapper sessions;
    @Resource private AiSessionMessageMapper messages;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService history;

    private static String content(String value) {
        if (value == null || value.length() > 16000
                || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))
                || value.codePoints().anyMatch(c ->
                c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE
                || Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t'))
            throw exception(MESSAGE_CONFIG_INVALID);
        return value; // Preserve exact submitted text; no normalization of content for idempotency.
    }
    private static List<Long> selectedIds(List<Long> ids) {
        if (ids == null) return null;
        if (ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0) || new HashSet<>(ids).size() != ids.size())
            throw exception(RETRIEVAL_SCOPE_INVALID);
        return ids.stream().sorted().toList();
    }
    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 unavailable", ex); }
    }
    private static String fingerprint(Long sessionId, String content, List<Long> selectedIds) {
        return fingerprint(sessionId, null, content, selectedIds);
    }
    private static String fingerprint(Long sessionId, Long targetId, String content, List<Long> selectedIds) {
        // Preserve SEND:v1 exactly; retries bind a different request kind and the exact target.
        MessageDigest digest = sha256();
        digest.update((targetId == null ? "SEND:v1" : "REGENERATE:v1").getBytes(StandardCharsets.US_ASCII));
        digest.update(ByteBuffer.allocate(Long.BYTES).putLong(sessionId).array());
        if (targetId != null) digest.update(ByteBuffer.allocate(Long.BYTES).putLong(targetId).array());
        byte[] text = content.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(text.length).array());
        digest.update(text);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(selectedIds == null ? -1 : selectedIds.size()).array());
        if (selectedIds != null) for (Long id : selectedIds) digest.update(ByteBuffer.allocate(Long.BYTES).putLong(id).array());
        return HexFormat.of().formatHex(digest.digest());
    }

    private boolean canRetrieve(AiAccessContext actor, AiAgentDO agent) {
        return Boolean.TRUE.equals(agent.getKnowledgeEnabled()) && access.hasFunction(actor, KNOWLEDGE_RETRIEVE);
    }
    private RetrievalScope resolveScope(AiAccessContext actor, AiAgentDO agent, List<Long> selectedIds) {
        if (canRetrieve(actor, agent)) return policy.resolveRetrievalScope(actor, agent.getId(), selectedIds);
        // No implicit permission to search. General chat/explicit empty remains a real empty accepted scope.
        if (selectedIds != null && !selectedIds.isEmpty()) throw exception(RETRIEVAL_SCOPE_INVALID);
        return new RetrievalScope(actor.getTenantId(), actor.getUserId(), agent.getId(), agent.getRevision(), Map.of());
    }
    private void recheckScope(AiAccessContext actor, AiAgentDO agent, RetrievalScope accepted) {
        if (!Objects.equals(actor.getTenantId(), accepted.tenantId()) || !Objects.equals(actor.getUserId(), accepted.userId())
                || !Objects.equals(agent.getId(), accepted.agentId()) || !Objects.equals(agent.getRevision(), accepted.agentRevision()))
            throw exception(RETRIEVAL_SCOPE_INVALID);
        if (canRetrieve(actor, agent)) policy.recheckRetrievalScope(actor, accepted);
        else if (!accepted.knowledges().isEmpty()) throw exception(RETRIEVAL_SCOPE_INVALID);
    }

    @Override
    public AiSessionMessageAccepted acceptSend(SendReqVO req) {
        if (req == null || req.sessionId() == null || req.sessionId() <= 0 || req.clientRequestId() == null
                || !req.clientRequestId().matches("[A-Za-z0-9_-]{1,64}")) throw exception(MESSAGE_CONFIG_INVALID);
        String text = content(req.content());
        List<Long> selected = selectedIds(req.scopeKnowledgeIds());
        String hash = fingerprint(req.sessionId(), text, selected);
        AiAccessContext initial = access.authorize();
        AiSessionDO hint = access.owned(initial, req.sessionId(), false);
        access.requireAgent(initial, hint.getAgentId());
        return access.transaction(() -> {
            // All session admission paths share agent -> session -> message. No parent-model/config locking here.
            AiAgentDO agent = access.lockAgent(initial, hint.getAgentId());
            AiSessionDO session = access.owned(initial, req.sessionId(), true);
            AiAccessContext actor = access.refresh(initial);
            if (!Objects.equals(session.getAgentId(), agent.getId())) throw exception(SESSION_REVISION_CONFLICT);
            access.recheckAgent(actor, agent);
            AiModelDO model = access.requireModel(actor, agent);
            // Even a replay has to pass current authorization, including any explicit selected IDs.
            RetrievalScope scope = resolveScope(actor, agent, selected);
            AiSessionMessageDO existing = messages.findRequest(session, req.clientRequestId());
            if (existing != null) {
                AiSessionMessageAccepted receipt = replay(session, existing, text, selected, hash);
                AiAccessContext current = access.refresh(actor);
                access.recheckAgent(current, agent);
                access.requireModel(current, agent);
                recheckScope(current, agent, scope);
                return receipt;
            }
            if (messages.generating(session) != null) throw exception(MESSAGE_GENERATING);
            AiAcceptedRetrievalScope accepted = boundedScope(scope);
            AiAccessContext current = access.refresh(actor);
            access.recheckAgent(current, agent);
            model = access.requireModel(current, agent);
            recheckScope(current, agent, scope);

            AiSessionMessageDO user = baseMessage(session, USER, COMPLETED);
            user.setParts(List.of(AiSessionMessagePart.text("text-1", text)));
            user.setEvidenceVersion(EVIDENCE_VERSION);
            user.setDependencyRefs(List.of());
            insert(user);

            return createAttempt(session, agent, model, current, user.getId(), 1, SEND,
                    req.clientRequestId(), selected, hash, accepted);
        });
    }

    private static AiAcceptedRetrievalScope boundedScope(RetrievalScope scope) {
        AiAcceptedRetrievalScope accepted = AiAcceptedRetrievalScope.from(scope);
        if (scope.knowledges().values().stream().mapToLong(kb -> kb.documents().size()).sum() > 4096
                || JsonUtils.toJsonByte(accepted).length > MAX_SCOPE_BYTES) throw exception(RETRIEVAL_SCOPE_INVALID);
        return accepted;
    }

    private AiSessionMessageAccepted createAttempt(AiSessionDO session, AiAgentDO agent, AiModelDO model,
            AiAccessContext current, Long parentId, int attemptNo, String kind, String clientRequestId,
            List<Long> selected, String hash, AiAcceptedRetrievalScope accepted) {
        AiSessionMessageDO assistant = baseMessage(session, ASSISTANT, GENERATING);
        assistant.setParts(List.of());
        // Unknown until T23 records the actual evidence & transitive dependencies.
        assistant.setEvidenceVersion(null);
        assistant.setDependencyRefs(null);
        assistant.setAgentRevision(agent.getRevision());
        assistant.setProviderId(model.getProviderId());
        assistant.setModelId(model.getId());
        assistant.setModel(model.getModel());
        assistant.setParentMessageId(parentId);
        assistant.setAttemptNo(attemptNo);
        assistant.setClientRequestId(clientRequestId);
        assistant.setRequestKind(kind);
        assistant.setRequestId(UUID.randomUUID().toString());
        assistant.setRequestFingerprint(hash);
        assistant.setScopeKnowledgeIds(selected);
        assistant.setAcceptedRetrievalScope(accepted);
        assistant.setRunDeadline(LocalDateTime.now().plusSeconds(300));
        assistant.setEventSeq(0);
        assistant.setJournalValid(true);
        modelGuard.capture(assistant, model);
        insert(assistant);
        AiRequestLogDO log = new AiRequestLogDO();
        log.setTenantId(session.getTenantId()); log.setUserId(current.getUserId());
        log.setOwnerDeptId(current.getDeptId()); log.setAgentId(agent.getId()); log.setSessionId(session.getId());
        log.setBizType(1); log.setBizId(assistant.getId()); log.setRequestId(assistant.getRequestId());
        log.setProviderId(model.getProviderId()); log.setModelId(model.getId()); log.setModel(model.getModel());
        log.setPlatform(model.getPlatform()); log.setStatus(10); log.setModelCallCount(0);
        log.setBeginTime(LocalDateTime.now());
        if (logs.insert(log) != 1) throw exception(SESSION_REVISION_CONFLICT);
        if (sessions.update(null, sessions.exact(session).set("model_id", model.getId())
                .set("updater", current.getUserId().toString()).set("update_time", LocalDateTime.now())) != 1)
            throw exception(SESSION_REVISION_CONFLICT);
        // Caller returns this receipt only after the enclosing admission transaction commits.
        return new AiSessionMessageAccepted(session.getId(), parentId, assistant.getId(), GENERATING, true);
    }

    private record RetryInput(Long parentId, int attemptNo, String text, List<Long> selected) {}

    private static boolean terminal(AiSessionMessageDO attempt) {
        return attempt != null && ASSISTANT.equals(attempt.getRole()) && attempt.getStatus() != null
                && attempt.getStatus() >= COMPLETED && attempt.getStatus() <= STOPPED;
    }

    /** Never authorize retry using the old answer's evidence, parts or accepted scope. */
    private RetryInput retryInput(AiAccessContext actor, AiSessionDO session, AiSessionMessageDO target) {
        if (!terminal(target) || target.getId() == null || target.getParentMessageId() == null
                || target.getAttemptNo() == null || target.getAttemptNo() < 1 || target.getAttemptNo() == Integer.MAX_VALUE
                || target.getRequestId() == null || !(target.getAttemptNo() == 1 ? SEND : REGENERATE).equals(target.getRequestKind()))
            throw exception(SESSION_REVISION_CONFLICT);
        AiSessionMessageDO parent = messages.findMessage(session, target.getParentMessageId());
        if (parent == null || !USER.equals(parent.getRole()) || !Objects.equals(parent.getStatus(), COMPLETED)
                || parent.getId() >= target.getId() || parent.getParts() == null || parent.getParts().size() != 1
                || parent.getParts().getFirst() == null || !"text".equals(parent.getParts().getFirst().partType())
                || !history.canReadMessage(actor, session, parent)) throw exception(MESSAGE_ACCESS_RESTRICTED);
        String text = content(parent.getParts().getFirst().text());
        // The first SEND is the immutable source of the original selection and question fingerprint.
        AiSessionMessageDO first = messages.firstAttempt(session, parent.getId());
        if (!terminal(first) || !SEND.equals(first.getRequestKind()) || first.getRequestId() == null
                || first.getId() <= parent.getId() || first.getId() > target.getId()) throw exception(SESSION_REVISION_CONFLICT);
        List<Long> selected = selectedIds(first.getScopeKnowledgeIds());
        if (!Objects.equals(first.getScopeKnowledgeIds(), selected) || !Objects.equals(target.getScopeKnowledgeIds(), selected)
                || !Objects.equals(first.getRequestFingerprint(), fingerprint(session.getId(), text, selected)))
            throw exception(SESSION_REVISION_CONFLICT);
        return new RetryInput(parent.getId(), target.getAttemptNo(), text, selected);
    }

    private AiSessionMessageDO latestTarget(AiSessionDO session) {
        AiSessionMessageDO parent = messages.latestUser(session);
        return parent == null ? null : messages.latestAttempt(session, parent.getId());
    }

    @Override
    public AiSessionMessageAccepted acceptRegenerate(RegenerateReqVO req) {
        if (req == null || req.sessionId() == null || req.sessionId() <= 0 || req.messageId() == null || req.messageId() <= 0
                || req.clientRequestId() == null || !req.clientRequestId().matches("[A-Za-z0-9_-]{1,64}"))
            throw exception(MESSAGE_CONFIG_INVALID);
        AiAccessContext initial = access.authorize();
        AiSessionDO hint = access.owned(initial, req.sessionId(), false);
        access.requireAgent(initial, hint.getAgentId());
        return access.transaction(() -> {
            AiAgentDO agent = access.lockAgent(initial, hint.getAgentId());
            AiSessionDO session = access.owned(initial, req.sessionId(), true);
            AiAccessContext actor = access.refresh(initial);
            if (!Objects.equals(session.getAgentId(), agent.getId())) throw exception(SESSION_REVISION_CONFLICT);
            access.recheckAgent(actor, agent);
            access.requireModel(actor, agent);

            // Replay precedes latest-round and slot constraints, but never bypasses current authorization.
            AiSessionMessageDO existing = messages.findRequest(session, req.clientRequestId());
            if (existing != null && !REGENERATE.equals(existing.getRequestKind())) throw exception(REQUEST_DUPLICATE);
            AiSessionMessageDO target;
            if (existing == null) {
                if (messages.generating(session) != null) throw exception(MESSAGE_GENERATING);
                target = latestTarget(session);
                if (target == null || !Objects.equals(target.getId(), req.messageId())) throw exception(SESSION_REVISION_CONFLICT);
            } else {
                target = messages.retryTarget(session, req.messageId());
                if (target == null) throw exception(REQUEST_DUPLICATE);
            }
            RetryInput input = retryInput(actor, session, target);
            String hash = fingerprint(session.getId(), req.messageId(), input.text(), input.selected());
            if (existing != null && (!ASSISTANT.equals(existing.getRole()) || existing.getRequestId() == null
                    || !Objects.equals(existing.getRequestFingerprint(), hash) || !Objects.equals(existing.getParentMessageId(), input.parentId())
                    || !Objects.equals(existing.getScopeKnowledgeIds(), input.selected())
                    || !Objects.equals(existing.getAttemptNo(), input.attemptNo() + 1) || existing.getStatus() == null
                    || existing.getStatus() < GENERATING || existing.getStatus() > STOPPED)) throw exception(REQUEST_DUPLICATE);
            RetrievalScope scope = resolveScope(actor, agent, input.selected());
            AiAcceptedRetrievalScope accepted = boundedScope(scope);
            AiAccessContext current = access.refresh(actor);
            access.recheckAgent(current, agent);
            AiModelDO model = access.requireModel(current, agent);
            recheckScope(current, agent, scope);
            if (existing != null) return new AiSessionMessageAccepted(session.getId(), input.parentId(), existing.getId(), existing.getStatus(), false);
            return createAttempt(session, agent, model, current, input.parentId(), input.attemptNo() + 1,
                    REGENERATE, req.clientRequestId(), input.selected(), hash, accepted);
        });
    }

    private Long retryEligible(AiAccessContext actor, AiAgentDO agent, AiSessionDO session) {
        AiSessionMessageDO target = latestTarget(session);
        if (!terminal(target)) return null;
        try {
            RetryInput input = retryInput(actor, session, target);
            RetrievalScope scope = resolveScope(actor, agent, input.selected());
            boundedScope(scope);
            AiAccessContext current = access.refresh(actor);
            access.recheckAgent(current, agent);
            if (access.usableModel(current, agent) == null) return null;
            recheckScope(current, agent, scope);
            return target.getId();
        } catch (ServiceException ex) {
            // A revoked original selection or invalid parent does not prohibit an unrelated new SEND.
            return null;
        }
    }

    @Override
    public AiSessionRoundStateRespVO roundStateMy(Long sessionId, String clientRequestId) {
        if (clientRequestId != null && !clientRequestId.matches("[A-Za-z0-9_-]{1,64}"))
            throw exception(MESSAGE_CONFIG_INVALID);
        AiAccessContext initial = access.authorize();
        AiSessionDO hint = access.owned(initial, sessionId, false);
        access.requireAgent(initial, hint.getAgentId());
        return access.transaction(() -> {
            // The same agent -> session -> message order as admission and worker commits.
            // The owned session lock also fences stop, expiry and deletion while reading the slot/receipt.
            AiAgentDO agent = access.lockAgent(initial, hint.getAgentId());
            AiSessionDO session = access.owned(initial, sessionId, true);
            AiAccessContext actor = access.refresh(initial);
            if (!Objects.equals(session.getAgentId(), agent.getId())) throw exception(RESOURCE_ACCESS_DENIED);
            access.recheckAgent(actor, agent);
            AiSessionMessageDO active = messages.generating(session);
            AiSessionRoundStateRespVO.RequestReceipt receipt = null;
            if (clientRequestId != null) {
                AiSessionMessageDO accepted = messages.findRoundRequest(session, clientRequestId);
                if (accepted != null) {
                    if (accepted.getStatus() == null || accepted.getStatus() < GENERATING || accepted.getStatus() > STOPPED
                            || accepted.getParentMessageId() == null
                            || messages.findUserReceiptParent(session, accepted.getParentMessageId()) == null)
                        throw exception(SESSION_REVISION_CONFLICT);
                    receipt = new AiSessionRoundStateRespVO.RequestReceipt(session.getId(), accepted.getParentMessageId(),
                            accepted.getId(), accepted.getStatus());
                }
            }
            // Refresh authorization and model eligibility after the indexed reads; slot and receipt remain locked.
            AiAccessContext current = access.refresh(actor);
            AiSessionDO checked = access.owned(current, sessionId, true);
            if (!Objects.equals(checked.getAgentId(), agent.getId())) throw exception(RESOURCE_ACCESS_DENIED);
            access.recheckAgent(current, agent);
            boolean canSend = active == null && access.usableModel(current, agent) != null;
            current = access.refresh(current);
            access.recheckAgent(current, agent);
            // Model/provider availability can change independently of the agent and session locks.
            canSend = canSend && access.usableModel(current, agent) != null;
            Long regeneratableMessageId = canSend ? retryEligible(current, agent, checked) : null;
            current = access.refresh(current);
            access.recheckAgent(current, agent);
            canSend = canSend && access.usableModel(current, agent) != null;
            return new AiSessionRoundStateRespVO(session.getId(), active == null ? null : active.getId(), canSend, receipt,
                    canSend ? regeneratableMessageId : null);
        });
    }

    private static AiSessionMessageDO baseMessage(AiSessionDO session, String role, int status) {
        AiSessionMessageDO message = new AiSessionMessageDO();
        message.setTenantId(session.getTenantId());
        message.setSessionId(session.getId());
        message.setRole(role);
        message.setStatus(status);
        message.setActiveAnswer(false);
        message.setCreator(session.getUserId().toString());
        return message;
    }
    private void insert(AiSessionMessageDO row) {
        if (messages.insert(row) != 1 || row.getId() == null) throw exception(SESSION_REVISION_CONFLICT);
    }
    private AiSessionMessageAccepted replay(AiSessionDO session, AiSessionMessageDO assistant, String text,
                                            List<Long> selectedIds, String hash) {
        if (!ASSISTANT.equals(assistant.getRole()) || !SEND.equals(assistant.getRequestKind()) || !Objects.equals(assistant.getAttemptNo(), 1)
                || !Objects.equals(hash, assistant.getRequestFingerprint()) || !Objects.equals(selectedIds, assistant.getScopeKnowledgeIds())
                || assistant.getParentMessageId() == null || assistant.getStatus() == null || assistant.getStatus() < GENERATING
                || assistant.getStatus() > STOPPED) throw exception(REQUEST_DUPLICATE);
        AiSessionMessageDO user = messages.findMessage(session, assistant.getParentMessageId());
        if (user == null || !USER.equals(user.getRole()) || !Objects.equals(user.getStatus(), COMPLETED)
                || user.getParts() == null || user.getParts().size() != 1 || !"text".equals(user.getParts().getFirst().partType())
                || !Objects.equals(text, user.getParts().getFirst().text())) throw exception(REQUEST_DUPLICATE);
        return new AiSessionMessageAccepted(session.getId(), user.getId(), assistant.getId(), assistant.getStatus(), false);
    }

}
