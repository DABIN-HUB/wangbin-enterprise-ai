package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackMyRespVO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback.AiSessionMessageFeedbackSaveReqVO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageFeedbackDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.AiSessionMessageFeedbackMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.AiSessionMessageMapper;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Function;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;

@Service("enterpriseAiSessionMessageFeedbackService")
public class AiSessionMessageFeedbackServiceImpl implements AiSessionMessageFeedbackService {
    private static final int ACTIVE = 0, CLOSED = 1;
    @Resource private AiSessionAccess access;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiSessionMessageFeedbackMapper feedback;
    @Resource private AiHistoryAccessService history;

    @Override
    public AiSessionMessageFeedbackMyRespVO save(AiSessionMessageFeedbackSaveReqVO request) {
        if (request == null || !validType(request.feedbackType())) throw exception(MESSAGE_CONFIG_INVALID);
        String comment = normalizeComment(request.comment());
        return withTarget(request.messageId(), target -> {
            AiSessionMessageFeedbackDO row = find(target, false);
            recheck(target);
            if (row == null) {
                row = new AiSessionMessageFeedbackDO();
                row.setTenantId(target.actor().getTenantId());
                row.setMessageId(target.message().getId());
                row.setUserId(target.actor().getUserId());
                row.setFeedbackType(request.feedbackType());
                row.setComment(comment);
                row.setStatus(ACTIVE);
                row.setCreator(target.actor().getUserId().toString());
                row.setUpdater(target.actor().getUserId().toString());
                if (feedback.insert(row) != 1 || row.getId() == null) throw exception(SESSION_REVISION_CONFLICT);
            } else if (!Objects.equals(row.getStatus(), ACTIVE) || !Objects.equals(row.getFeedbackType(), request.feedbackType())
                    || !Objects.equals(row.getComment(), comment)) {
                // Explicitly set null to clear the previous comment; re-enable the same unique row.
                if (feedback.update(null, feedback.exact(row).set("status", ACTIVE).set("feedback_type", request.feedbackType())
                        .set("comment", comment).set("updater", target.actor().getUserId().toString())
                        .set("update_time", LocalDateTime.now())) != 1) throw exception(SESSION_REVISION_CONFLICT);
            }
            AiSessionMessageFeedbackDO saved = find(target, true);
            if (saved == null || !Objects.equals(saved.getId(), row.getId())
                    || !Objects.equals(saved.getFeedbackType(), request.feedbackType()) || !Objects.equals(saved.getComment(), comment))
                throw exception(SESSION_REVISION_CONFLICT);
            return project(saved);
        });
    }

    @Override
    public AiSessionMessageFeedbackMyRespVO my(Long messageId) {
        return withTarget(messageId, target -> project(find(target, true)));
    }

    @Override
    public boolean delete(Long messageId) {
        return withTarget(messageId, target -> {
            AiSessionMessageFeedbackDO row = find(target, true);
            recheck(target);
            if (row != null && feedback.update(null, feedback.exact(row).set("status", CLOSED)
                    .set("updater", target.actor().getUserId().toString()).set("update_time", LocalDateTime.now())) != 1)
                throw exception(SESSION_REVISION_CONFLICT);
            if (find(target, true) != null) throw exception(SESSION_REVISION_CONFLICT);
            return true;
        });
    }

    private record Target(AiAccessContext actor, AiAgentDO agent, AiSessionDO session, AiSessionMessageDO message) {}

    private <T> T withTarget(Long messageId, Function<Target, T> work) {
        if (messageId == null || messageId <= 0) throw exception(MESSAGE_CONFIG_INVALID);
        try {
            var initial = access.authorize();
            var actor = access.refresh(initial);
            AiSessionDO hint = ownedMessageHint(actor, messageId);
            return access.transaction(() -> {
                // Match T21/T23/T24/T27 order; acquire feedback only after the exact message lock.
                Target target = lockTarget(actor, hint, messageId);
                T result = work.apply(target);
                recheck(target);
                return result;
            });
        } catch (ServiceException ex) { throw ex; }
        catch (RuntimeException ex) {
            // Do not propagate persistence/serialization exceptions that may contain private comments.
            throw exception(SESSION_REVISION_CONFLICT);
        }
    }

    private AiSessionDO ownedMessageHint(AiAccessContext actor, Long messageId) {
        try {
            var hint = messages.sessionHint(actor.getTenantId(), messageId);
            if (hint == null) throw exception(MESSAGE_ACCESS_RESTRICTED);
            var session = access.owned(actor, hint.getSessionId(), false);
            access.requireAgent(actor, session.getAgentId());
            return session;
        } catch (RuntimeException ex) { throw exception(MESSAGE_ACCESS_RESTRICTED); }
    }

    private Target lockTarget(AiAccessContext initial, AiSessionDO hint, Long messageId) {
        try {
            var agent = access.lockAgent(initial, hint.getAgentId());
            var session = access.owned(initial, hint.getId(), true);
            var actor = access.refresh(initial);
            if (!Objects.equals(session.getAgentId(), agent.getId())) throw exception(MESSAGE_ACCESS_RESTRICTED);
            access.recheckAgent(actor, agent);
            var message = messages.findMessage(session, messageId);
            requireReadable(actor, session, message);
            return new Target(actor, agent, session, message);
        } catch (RuntimeException ex) { throw exception(MESSAGE_ACCESS_RESTRICTED); }
    }

    private void recheck(Target target) {
        try {
            var actor = access.refresh(target.actor());
            var session = access.owned(actor, target.session().getId(), false);
            if (!Objects.equals(session.getAgentId(), target.agent().getId())) throw exception(MESSAGE_ACCESS_RESTRICTED);
            access.recheckAgent(actor, target.agent());
            var message = messages.readMessage(session, target.message().getId());
            if (!Objects.equals(message, target.message())) throw exception(MESSAGE_ACCESS_RESTRICTED);
            requireReadable(actor, session, message);
        } catch (RuntimeException ex) { throw exception(MESSAGE_ACCESS_RESTRICTED); }
    }

    private void requireReadable(AiAccessContext actor, AiSessionDO session, AiSessionMessageDO message) {
        if (message == null || !ASSISTANT.equals(message.getRole()) || !Objects.equals(message.getStatus(), COMPLETED)
                || !history.canReadMessage(actor, session, message)) throw exception(MESSAGE_ACCESS_RESTRICTED);
    }

    private AiSessionMessageFeedbackDO find(Target target, boolean activeOnly) {
        var row = feedback.findMy(target.actor().getTenantId(), target.message().getId(), target.actor().getUserId(), activeOnly);
        if (row != null && (!Objects.equals(row.getStatus(), ACTIVE) && !Objects.equals(row.getStatus(), CLOSED)
                || !validType(row.getFeedbackType()))) throw exception(SESSION_REVISION_CONFLICT);
        return row;
    }

    private static AiSessionMessageFeedbackMyRespVO project(AiSessionMessageFeedbackDO row) {
        return row == null ? null : new AiSessionMessageFeedbackMyRespVO(row.getMessageId(), row.getFeedbackType(),
                row.getComment(), row.getUpdateTime());
    }

    private static boolean validType(String type) { return "LIKE".equals(type) || "DISLIKE".equals(type); }

    private static String normalizeComment(String value) {
        if (value == null) return null;
        if (value.length() > 1000 || value.codePoints().anyMatch(c -> c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE
                || Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t')) throw exception(MESSAGE_CONFIG_INVALID);
        return value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c)) ? null : value;
    }
}
