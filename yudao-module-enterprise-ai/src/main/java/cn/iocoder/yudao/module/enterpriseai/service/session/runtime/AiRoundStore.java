package cn.iocoder.yudao.module.enterpriseai.service.session.runtime;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import cn.iocoder.yudao.module.enterpriseai.service.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidenceService.Round;
import cn.iocoder.yudao.module.enterpriseai.service.session.orchestration.AiIntentPlan.Usage;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;

@Service
public class AiRoundStore {
    @Resource private AiSessionAccess access;
    @Resource private AiSessionMapper sessions;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiRequestLogMapper logs;
    @Resource private AiHistoryAccessService history;
    @Resource private AiEvidenceService evidence;
    @Resource private AiRoundModelGuard modelGuard;
    @Resource private AiRoundJournal journal;

    public AiSessionMessageDO owned(AiAccessContext actor, Long id) {
        var hint = messages.sessionHint(actor.getTenantId(), id);
        if (hint == null) throw exception(MESSAGE_ACCESS_RESTRICTED);
        var session = access.owned(access.refresh(actor), hint.getSessionId(), false);
        var row = messages.readMessage(session, id);
        if (row == null || !ASSISTANT.equals(row.getRole()) || row.getRequestId() == null) throw exception(MESSAGE_ACCESS_RESTRICTED);
        return row;
    }
    public Round claim(AiAccessContext actor, AiSessionMessageDO accepted) {
        return access.transaction(() -> {
            var hint = access.owned(actor, accepted.getSessionId(), false);
            var agent = access.lockAgent(actor, hint.getAgentId());
            var session = access.owned(actor, hint.getId(), true);
            var current = access.refresh(actor); access.recheckAgent(current, agent);
            var row = messages.findMessage(session, accepted.getId());
            if (row == null || !Objects.equals(row.getRequestId(), accepted.getRequestId()) ||
                    !Objects.equals(row.getAgentRevision(), agent.getRevision()) || row.getWorkerToken() != null ||
                    !Objects.equals(row.getStatus(), GENERATING) || !Boolean.TRUE.equals(row.getJournalValid())) return null;
            modelGuard.verify(current, agent, row);
            journal.verify(row);
            String token = UUID.randomUUID().toString();
            if (messages.update(null, messages.generatingExact(row).isNull("worker_token")
                    .apply("run_deadline > CURRENT_TIMESTAMP(3)").set("worker_token", token)
                    .setSql("lease_until = LEAST(run_deadline, DATE_ADD(CURRENT_TIMESTAMP(3), INTERVAL 30 SECOND))")) != 1) return null;
            return new Round(current, agent.getId(), session.getId(), row.getId(), row.getRequestId(), row.getAgentRevision(), token);
        });
    }
    public AiHistoryAccessService.PlanningRound check(Round round, boolean lock, boolean known) {
        var state = history.planningRound(round, lock);
        modelGuard.verify(state);
        if (known || state.message().getEvidenceVersion() != null) evidence.recheckDependencies(round);
        return state;
    }
    public void renew(Round round) {
        access.transaction(() -> {
            var state = check(round, true, false);
            journal.verify(state.message());
            if (messages.update(null, messages.workerExact(state.message())
                    .setSql("lease_until = LEAST(run_deadline, DATE_ADD(CURRENT_TIMESTAMP(3), INTERVAL 30 SECOND))")) != 1)
                throw exception(SESSION_REVISION_CONFLICT);
            return null;
        });
    }
    private void log(AiSessionMessageDO row, Consumer<UpdateWrapper<AiRequestLogDO>> changes) {
        var update = logs.running(row); changes.accept(update);
        if (logs.update(null, update) != 1) throw exception(SESSION_REVISION_CONFLICT);
    }
    public void modelCall(Round round) {
        access.transaction(() -> {
            var row = check(round, true, true).message();
            if (messages.update(null, messages.workerExact(row).set("input_tokens", null).set("output_tokens", null)
                    .set("total_tokens", null)) != 1) throw exception(SESSION_REVISION_CONFLICT);
            log(row, u -> u.lt("model_call_count", 2).setSql("model_call_count = model_call_count + 1")
                    .set("input_tokens", null).set("output_tokens", null).set("total_tokens", null));
            return null;
        });
    }
    public void usage(Round round, Usage usage) {
        access.transaction(() -> {
            var row = check(round, true, true).message();
            Long in = usage == null ? null : usage.inputTokens(), out = usage == null ? null : usage.outputTokens(), total = usage == null ? null : usage.totalTokens();
            if (messages.update(null, messages.workerExact(row).set("input_tokens", in).set("output_tokens", out)
                    .set("total_tokens", total)) != 1) throw exception(SESSION_REVISION_CONFLICT);
            log(row, u -> u.set("input_tokens", in).set("output_tokens", out).set("total_tokens", total));
            return null;
        });
    }
    public void event(Round round, String name, Object data, String text, String stage, String status, long elapsed) {
        access.transaction(() -> {
            var row = check(round, true, text != null || name.equals("refs") || name.equals("usage")).message();
            var update = messages.workerExact(row).set("event_seq", row.getEventSeq()+1);
            if (text != null) {
                if (text.length() > 65536) throw exception(MESSAGE_CONFIG_INVALID);
                update.set("parts", JsonUtils.toJsonString(List.of(AiSessionMessagePart.text("text-1", text))));
            }
            if (stage != null) {
                if (!stage.matches("START|INTENT|SCOPE|RETRIEVAL|EVIDENCE|TOOL|GENERATING") || !status.matches("RUNNING|DONE|SKIPPED|FAILED"))
                    throw exception(MESSAGE_CONFIG_INVALID);
                log(row, u -> u.set("active_stage", status.equals("RUNNING") ? stage : null)
                        .setSql(status.equals("RUNNING") ? "stage_started_at = CURRENT_TIMESTAMP(3)" : "stage_started_at = NULL")
                        .setSql("stage_summary = JSON_SET(COALESCE(stage_summary, JSON_OBJECT()), '$." + stage
                        + "', JSON_OBJECT('status','" + status + "','durationMs'," + Math.max(0, elapsed) + "))"));
            }
            if (messages.update(null, update) != 1) throw exception(SESSION_REVISION_CONFLICT);
            // Redis append inside the short row transaction. Readers require the committed DB watermark;
            // a Redis-ahead rollback or missing entry is never replayed as a valid continuation.
            journal.append(row, name, data);
            return null;
        });
    }
    public void complete(Round round, Usage usage) {
        access.transaction(() -> {
            var state = check(round, true, true); var row = state.message();
            if (row.getParts() == null || row.getParts().isEmpty()) throw exception(MESSAGE_CONFIG_INVALID);
            int prior = messages.update(null, new UpdateWrapper<AiSessionMessageDO>().eq("tenant_id", row.getTenantId())
                    .eq("session_id", row.getSessionId()).eq("parent_message_id", row.getParentMessageId())
                    .eq("role", ASSISTANT).eq("status", COMPLETED).eq("active_answer", true).set("active_answer", false));
            if (prior > 1) throw exception(SESSION_REVISION_CONFLICT);
            var update = messages.workerExact(row).set("active_answer", true)
                    .set("input_tokens", usage == null ? null : usage.inputTokens())
                    .set("output_tokens", usage == null ? null : usage.outputTokens())
                    .set("total_tokens", usage == null ? null : usage.totalTokens());
            finish(row, update, COMPLETED, null, true);
            return null;
        });
    }
    /** Caller holds exact session and message locks. Terminal update and log closure are atomic. */
    private void finish(AiSessionMessageDO row, UpdateWrapper<AiSessionMessageDO> update, int status, String code, boolean strictJournal) {
        boolean valid = Boolean.TRUE.equals(row.getJournalValid()) && row.getEventSeq() != null && row.getEventSeq() > 0;
        if (valid) try { journal.append(row, "done", Map.of("status", status)); }
        catch (RuntimeException ex) { if (strictJournal) throw ex; valid = false; }
        if (messages.update(null, update.set("status", status).set("error_code", code).set("journal_valid", valid)
                .set("event_seq", valid ? row.getEventSeq()+1 : row.getEventSeq())
                .set("lease_until", null)) != 1) throw exception(SESSION_REVISION_CONFLICT);
        log(row, u -> u.setSql("stage_summary = CASE WHEN active_stage IS NULL THEN stage_summary ELSE JSON_SET(COALESCE(stage_summary, JSON_OBJECT()), CONCAT('$.', active_stage), JSON_OBJECT('status','FAILED','durationMs',TIMESTAMPDIFF(MICROSECOND,stage_started_at,CURRENT_TIMESTAMP(3)) DIV 1000)) END")
                .setSql("active_stage = NULL, stage_started_at = NULL")
                .set("status", status == COMPLETED ? 20 : status == STOPPED ? 40 : 30)
                .set("error_code", code).setSql("end_time = CURRENT_TIMESTAMP, duration = TIMESTAMPDIFF(MICROSECOND, begin_time, CURRENT_TIMESTAMP(3)) DIV 1000"));
    }
    public void stop(AiAccessContext actor, Long sessionId, Long id) {
        access.transaction(() -> {
            var session = access.owned(access.refresh(actor), sessionId, true);
            var row = messages.findMessage(session, id);
            if (row == null || !ASSISTANT.equals(row.getRole())) throw exception(MESSAGE_ACCESS_RESTRICTED);
            if (Objects.equals(row.getStatus(), GENERATING)) finish(row, messages.generatingExact(row).set("active_answer", false), STOPPED, "USER_STOPPED", false);
            return null;
        });
    }
    public void stopDeleted(AiSessionDO session) {
        var active = messages.generating(session);
        if (active == null) return;
        var row = messages.findMessage(session, active.getId());
        finish(row, messages.generatingExact(row).set("active_answer", false), STOPPED, "SESSION_DELETED", false);
    }
    /** Narrow internal cleanup, even if user's authorization is no longer valid. Never loads content into a model. */
    public void fail(AiSessionMessageDO accepted, String token, String code, boolean onlyExpired) {
        access.transaction(() -> {
            var session = sessions.selectOne(new QueryWrapper<AiSessionDO>().eq("tenant_id", accepted.getTenantId())
                    .eq("id", accepted.getSessionId()).last("FOR UPDATE"));
            if (session == null) return null; // normal logical delete atomically stops active round first
            var row = messages.findMessage(session, accepted.getId());
            if (row == null || !Objects.equals(row.getStatus(), GENERATING) || !Objects.equals(row.getRequestId(), accepted.getRequestId())
                    || !Objects.equals(row.getAgentRevision(), accepted.getAgentRevision()) || !Objects.equals(row.getWorkerToken(), token)) return null;
            var update = messages.generatingExact(row).set("active_answer", false);
            if (token == null) update.isNull("worker_token"); else update.eq("worker_token", token);
            if (onlyExpired) {
                if (messages.selectCount(new QueryWrapper<AiSessionMessageDO>().eq("tenant_id", row.getTenantId()).eq("id", row.getId())
                        .apply("(run_deadline IS NULL OR run_deadline <= CURRENT_TIMESTAMP(3) OR (worker_token IS NOT NULL AND (lease_until IS NULL OR lease_until <= CURRENT_TIMESTAMP(3))))")) != 1L) return null;
                update.apply("(run_deadline IS NULL OR run_deadline <= CURRENT_TIMESTAMP(3) OR (worker_token IS NOT NULL AND (lease_until IS NULL OR lease_until <= CURRENT_TIMESTAMP(3))))");
            }
            if ("ROUND_RESTRICTED".equals(code)) {
                row.setJournalValid(false);
            }
            finish(row, update, FAILED, code, false);
            return null;
        });
    }
    public int expire(Long tenant) {
        var candidates = messages.selectList(new QueryWrapper<AiSessionMessageDO>().select("id", "session_id", "tenant_id", "request_id", "agent_revision", "worker_token")
                .eq("tenant_id", tenant).eq("role", ASSISTANT).eq("status", GENERATING)
                .apply("(run_deadline IS NULL OR run_deadline <= CURRENT_TIMESTAMP(3) OR (worker_token IS NOT NULL AND (lease_until IS NULL OR lease_until <= CURRENT_TIMESTAMP(3))))")
                .orderByAsc("run_deadline", "id").last("LIMIT 100"));
        for (var row : candidates) fail(row, row.getWorkerToken(), "ROUND_EXPIRED", true);
        return candidates.size();
    }
}
