package cn.iocoder.yudao.module.enterpriseai.dal.mysql.session;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;

/** Mutation callers must first hold the exact owned session lock. */
@Mapper
@Component("enterpriseAiSessionMessageMapper")
public interface AiSessionMessageMapper extends BaseMapperX<AiSessionMessageDO> {
    default QueryWrapper<AiSessionMessageDO> inSession(AiSessionDO session) {
        return new QueryWrapper<AiSessionMessageDO>().eq("tenant_id", session.getTenantId()).eq("session_id", session.getId());
    }
    default AiSessionMessageDO findRequest(AiSessionDO session, String key) {
        return selectOne(inSession(session).select("id", "role", "status", "request_kind", "request_fingerprint",
                        "scope_knowledge_ids", "parent_message_id", "attempt_no", "request_id")
                .eq("client_request_id", key).last("FOR UPDATE"));
    }
    /** Latest user, not the latest *assistant* record (regenerate appends only an assistant). */
    default AiSessionMessageDO latestUser(AiSessionDO session) {
        return selectOne(inSession(session).select("id").eq("role", USER)
                .orderByDesc("id").last("LIMIT 1 FOR UPDATE"));
    }
    /** Retry admission reads only immutable attempt identity and original selection, not answer/evidence. */
    private QueryWrapper<AiSessionMessageDO> attemptQuery(AiSessionDO session) {
        return inSession(session).select("id", "role", "status", "parent_message_id", "attempt_no",
                "request_kind", "request_fingerprint", "request_id", "scope_knowledge_ids").eq("role", ASSISTANT);
    }
    default AiSessionMessageDO retryTarget(AiSessionDO session, Long id) {
        return selectOne(attemptQuery(session).eq("id", id).last("FOR UPDATE"));
    }
    default AiSessionMessageDO firstAttempt(AiSessionDO session, Long parentId) {
        return selectOne(attemptQuery(session).eq("parent_message_id", parentId).eq("attempt_no", 1).last("FOR UPDATE"));
    }
    default AiSessionMessageDO latestAttempt(AiSessionDO session, Long parentId) {
        return selectOne(attemptQuery(session).eq("parent_message_id", parentId)
                .orderByDesc("attempt_no").last("LIMIT 1 FOR UPDATE"));
    }
    /** Recovery receipt only; never load content, accepted scope, or worker metadata. */
    default AiSessionMessageDO findRoundRequest(AiSessionDO session, String key) {
        return selectOne(inSession(session).select("id", "parent_message_id", "status")
                .eq("client_request_id", key).eq("role", ASSISTANT).in("request_kind", "SEND", "REGENERATE")
                .isNotNull("request_id").last("FOR UPDATE"));
    }
    default AiSessionMessageDO findUserReceiptParent(AiSessionDO session, Long id) {
        return selectOne(inSession(session).select("id").eq("id", id).eq("role", USER)
                .eq("status", COMPLETED).last("FOR UPDATE"));
    }
    default AiSessionMessageDO findMessage(AiSessionDO session, Long id) {
        return selectOne(inSession(session).eq("id", id).last("FOR UPDATE"));
    }
    default AiSessionMessageDO readMessage(AiSessionDO session, Long id) {
        return selectOne(inSession(session).eq("id", id));
    }
    default AiSessionMessageDO sessionHint(Long tenantId, Long messageId) {
        return selectOne(new QueryWrapper<AiSessionMessageDO>().select("id", "session_id")
                .eq("tenant_id", tenantId).eq("id", messageId));
    }
    default java.util.List<AiSessionMessageDO> recentActive(AiSessionDO session, Long beforeParent) {
        return selectList(inSession(session).select("id", "parent_message_id").eq("role", ASSISTANT).eq("status", COMPLETED).eq("active_answer", true)
                .lt("parent_message_id", beforeParent).orderByDesc("parent_message_id", "id").last("LIMIT 200"));
    }
    default java.util.List<AiSessionMessageDO> activeForParent(AiSessionDO session, Long parent) {
        return selectList(inSession(session).eq("role", ASSISTANT).eq("status", COMPLETED).eq("active_answer", true)
                .eq("parent_message_id", parent).last("LIMIT 2"));
    }
    default AiSessionMessageDO generating(AiSessionDO session) {
        return selectOne(inSession(session).select("id", "tenant_id", "session_id", "request_id", "agent_revision")
                .eq("generating_session_id", session.getId()).eq("role", ASSISTANT).eq("status", GENERATING).last("FOR UPDATE"));
    }
    default boolean liveWorker(AiSessionMessageDO message) {
        return selectCount(new QueryWrapper<AiSessionMessageDO>().eq("tenant_id", message.getTenantId())
                .eq("session_id", message.getSessionId()).eq("id", message.getId()).eq("role", ASSISTANT)
                .eq("status", GENERATING).eq("request_id", message.getRequestId()).eq("agent_revision", message.getAgentRevision())
                .eq("worker_token", message.getWorkerToken()).apply("lease_until > CURRENT_TIMESTAMP(3)")
                .apply("run_deadline > CURRENT_TIMESTAMP(3)")) == 1L;
    }
    default UpdateWrapper<AiSessionMessageDO> workerExact(AiSessionMessageDO message) {
        if (message.getWorkerToken() == null) throw new IllegalStateException("Missing worker claim");
        return generatingExact(message).eq("worker_token", message.getWorkerToken())
                .apply("lease_until > CURRENT_TIMESTAMP(3)").apply("run_deadline > CURRENT_TIMESTAMP(3)");
    }
    default UpdateWrapper<AiSessionMessageDO> generatingExact(AiSessionMessageDO message) {
        return new UpdateWrapper<AiSessionMessageDO>().eq("tenant_id", message.getTenantId()).eq("session_id", message.getSessionId())
                .eq("id", message.getId()).eq("role", ASSISTANT).eq("status", GENERATING)
                .eq("request_id", message.getRequestId()).eq("agent_revision", message.getAgentRevision());
    }
}
