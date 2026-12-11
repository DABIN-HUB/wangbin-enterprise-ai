package cn.iocoder.yudao.module.enterpriseai.service.operations;
import cn.iocoder.yudao.framework.common.biz.system.permission.dto.DeptDataPermissionRespDTO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.datapermission.core.util.DataPermissionUtils;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.usage.AiUsageMapper;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

/** Read-only operations; distinct from employee history, admission and feedback mutation. */
@Service
public class AiOperationsService {
    @Resource private AiAccessPolicyService policy;
    @Resource private AiOperationsMapper mapper;
    @Resource private AiUsageMapper usage;
    @Resource private AiHistoryAccessService history;
    @Resource private PlatformTransactionManager transactionManager;

    private record Read(AiAccessContext actor, String permission, AiOpsQuery query) {}
    private enum Kind { LOG, USAGE, SESSION, FEEDBACK }

    private AiAccessContext current(String permission) {
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || SecurityFrameworkUtils.getAuthentication() == null
                || !SecurityFrameworkUtils.getAuthentication().isAuthenticated() || SecurityFrameworkUtils.skipPermissionCheck()
                || login.getExpiresTime() != null && !LocalDateTime.now().isBefore(login.getExpiresTime()))
            throw exception(RESOURCE_ACCESS_DENIED);
        // Fresh framework scope calculation, not the per-login cached department data permission.
        login.setContext(null);
        var actor = policy.context();
        var info = new HashMap<String, String>(login.getInfo() == null ? Map.of() : login.getInfo());
        info.remove(LoginUser.INFO_KEY_DEPT_ID);
        if (actor.getDeptId() != null) info.put(LoginUser.INFO_KEY_DEPT_ID, actor.getDeptId().toString());
        login.setInfo(info);
        policy.requireFunction(actor, permission);
        return actor;
    }

    private AiAccessContext recheck(Read read) {
        var actor = current(read.permission());
        var before = read.actor();
        if (!Objects.equals(actor.getTenantId(), before.getTenantId()) || !Objects.equals(actor.getUserId(), before.getUserId())
                || !Objects.equals(actor.getDeptId(), before.getDeptId()) || !actor.getEnabledRoleIds().equals(before.getEnabledRoleIds())
                || !actor.getAncestorDeptIds().equals(before.getAncestorDeptIds()) || !actor.getDataPermission().equals(before.getDataPermission()))
            throw exception(RESOURCE_ACCESS_DENIED);
        return actor;
    }

    private Read prepare(String permission, Kind kind, AiOpsQueryReqVO req, boolean my, boolean boundedTime) {
        if (req == null || req.getPageNo() == null || req.getPageNo() < 1 || req.getPageSize() == null
                || req.getPageSize() < 1 || req.getPageSize() > 100) throw exception(MESSAGE_CONFIG_INVALID);
        for (Long id : new Long[]{req.getAgentId(),req.getModelId(),req.getUserId(),req.getOwnerDeptId(),req.getSessionId()})
            if (id != null && id <= 0) throw exception(MESSAGE_CONFIG_INVALID);
        if (req.getStatus() != null && (kind != Kind.LOG && kind != Kind.USAGE || !Set.of(10,20,30,40).contains(req.getStatus()))
                || req.getRequestId() != null && (kind != Kind.LOG || !req.getRequestId().matches("[A-Za-z0-9_-]{1,64}"))
                || req.getSessionId() != null && kind != Kind.LOG
                || req.getType() != null && (kind != Kind.FEEDBACK || !Set.of("LIKE","DISLIKE").contains(req.getType())))
            throw exception(MESSAGE_CONFIG_INVALID);
        LocalDateTime start = null, end = null;
        if (boundedTime) {
            LocalDateTime[] range = req.getTimeRange();
            if (range == null) {
                var today = LocalDate.now(); start = today.minusDays(6).atStartOfDay(); end = today.plusDays(1).atStartOfDay();
            } else {
                if (range.length != 2 || range[0] == null || range[1] == null) throw exception(MESSAGE_CONFIG_INVALID);
                start = range[0]; end = range[1];
            }
            if (start.getYear() < 1000 || end.getYear() > 9999 || !start.isBefore(end)
                    || Duration.between(start,end).compareTo(Duration.ofDays(93)) > 0) throw exception(MESSAGE_CONFIG_INVALID);
        }
        var actor = current(permission);
        DeptDataPermissionRespDTO scope = actor.getDataPermission();
        AiOpsQuery query = new AiOpsQuery(actor.getTenantId(), actor.getUserId(), !my && Boolean.TRUE.equals(scope.getAll()),
                my || Boolean.TRUE.equals(scope.getSelf()), my ? Set.of() : Set.copyOf(scope.getDeptIds()), start, end,
                req.getAgentId(), req.getModelId(), req.getUserId(), req.getOwnerDeptId(), req.getStatus(), req.getRequestId(),
                req.getSessionId(), req.getType(), ((long)req.getPageNo()-1)*req.getPageSize(), req.getPageSize());
        return new Read(actor, permission, query);
    }

    // Disable only the generic department interceptor around explicit scoped SQL, never around policy resolution.
    private static <T> T sql(Supplier<T> read) { return DataPermissionUtils.executeIgnore(read::get); }
    private <T> T snapshot(Supplier<T> read) {
        // Count and rows share one consistent DB snapshot. Authorization is checked outside the snapshot.
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(RESOURCE_ACCESS_DENIED);
        var tx = new TransactionTemplate(transactionManager);
        tx.setReadOnly(true);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        return tx.execute(status -> sql(read));
    }
    private <T> T finish(Read read, T value) { recheck(read); return value; }
    private static <T> PageResult<T> page(AiOpsQuery q, Supplier<Long> count, Supplier<List<T>> list) {
        long total = count.get();
        return new PageResult<>(q.offset() >= total ? List.of() : list.get(), total);
    }
    private static <T> T require(T value) { if (value == null) throw exception(RESOURCE_ACCESS_DENIED); return value; }

    public PageResult<AiRequestLogRespVO> logPage(AiOpsQueryReqVO req) {
        var read = prepare(REQUEST_LOG_QUERY, Kind.LOG, req, false, true); var q = read.query();
        return finish(read, snapshot(() -> page(q, () -> mapper.logCount(q), () -> mapper.logs(q))));
    }
    public AiRequestLogRespVO logGet(Long id) {
        if (id == null || id <= 0) throw exception(MESSAGE_CONFIG_INVALID);
        var read = prepare(REQUEST_LOG_QUERY, Kind.LOG, new AiOpsQueryReqVO(), false, false); var q = read.query();
        var row = snapshot(() -> {
            var value = require(mapper.log(q,id));
            value.setStages(stages(mapper.stages(q,id))); return value;
        });
        return finish(read,row);
    }
    private static List<AiRequestLogRespVO.Stage> stages(String json) {
        if (json == null || json.length() > 8192) return List.of();
        try {
            JsonNode root = JsonUtils.getObjectMapper().readTree(json);
            if (root == null || !root.isObject()) return List.of();
            List<AiRequestLogRespVO.Stage> result = new ArrayList<>();
            for (String stage : List.of("START","INTENT","SCOPE","RETRIEVAL","EVIDENCE","TOOL","GENERATING")) {
                var node = root.path(stage); var status = node.path("status");
                if (!status.isTextual() || !Set.of("RUNNING","DONE","SKIPPED","FAILED").contains(status.asText())) continue;
                var duration = node.path("durationMs");
                Long elapsed = duration.isIntegralNumber() && duration.canConvertToLong() && duration.asLong() >= 0
                        && duration.asLong() <= Duration.ofDays(93).toMillis() ? duration.asLong() : null;
                // T24 records status/duration only; no synthetic safeCount.
                result.add(new AiRequestLogRespVO.Stage(stage,status.asText(),elapsed,null));
            }
            return List.copyOf(result);
        } catch (RuntimeException ex) { return List.of(); }
    }
    public AiUsageSummaryVO logStatistics(AiOpsQueryReqVO req) { return summary(REQUEST_LOG_QUERY, Kind.LOG, req, false); }
    public AiUsageSummaryVO usageSummary(AiOpsQueryReqVO req) { return summary(USAGE_QUERY, Kind.USAGE, req, false); }
    public AiUsageSummaryVO mySummary(AiOpsQueryReqVO req) { return summary(SESSION_USE, Kind.USAGE, req, true); }
    private AiUsageSummaryVO summary(String permission, Kind kind, AiOpsQueryReqVO req, boolean my) {
        var read = prepare(permission,kind,req,my,true);
        return finish(read,sql(() -> usage.summary(read.query())));
    }
    public List<AiUsageTrendVO> usageTrend(AiOpsQueryReqVO req) {
        var read = prepare(USAGE_QUERY, Kind.USAGE, req, false,true);
        return finish(read,sql(() -> usage.trend(read.query())));
    }
    public PageResult<AiUsageModelVO> usagePage(AiOpsQueryReqVO req) {
        var read = prepare(USAGE_QUERY, Kind.USAGE, req, false,true); var q = read.query();
        return finish(read,snapshot(() -> page(q,() -> usage.groupCount(q),() -> usage.page(q))));
    }
    public PageResult<AiSessionOpsRespVO> sessionPage(AiOpsQueryReqVO req) {
        var read = prepare(SESSION_QUERY, Kind.SESSION, req,false,true); var q = read.query();
        var result = snapshot(() -> page(q,() -> mapper.sessionCount(q),() -> mapper.sessions(q)));
        recheck(read);
        for (var row : result.getList()) if (!row.equals(sql(() -> mapper.session(q,row.getId())))) throw exception(RESOURCE_ACCESS_DENIED);
        return finish(read,result);
    }
    public AiSessionOpsRespVO sessionGet(Long id) {
        if (id == null || id <= 0) throw exception(MESSAGE_CONFIG_INVALID);
        var read = prepare(SESSION_QUERY,Kind.SESSION,new AiOpsQueryReqVO(),false,false); var q = read.query();
        var value = require(sql(() -> mapper.session(q,id)));
        recheck(read);
        if (!value.equals(sql(() -> mapper.session(q,id)))) throw exception(RESOURCE_ACCESS_DENIED);
        return finish(read,value);
    }
    public PageResult<AiSessionMessageOpsRespVO> messagePage(Long id, int pageNo, int pageSize) {
        if (id == null || id <= 0) throw exception(MESSAGE_CONFIG_INVALID);
        var req = new AiOpsQueryReqVO(); req.setPageNo(pageNo); req.setPageSize(pageSize);
        var read = prepare(SESSION_QUERY,Kind.SESSION,req,false,false); var q = read.query();
        var session = require(sql(() -> mapper.session(q,id)));
        var result = snapshot(() -> {
            if (!session.equals(mapper.session(q,id))) throw exception(RESOURCE_ACCESS_DENIED);
            return page(q,() -> mapper.messageCount(q,id),() -> mapper.messages(q,id));
        });
        recheck(read);
        if (!session.equals(sql(() -> mapper.session(q,id)))) throw exception(RESOURCE_ACCESS_DENIED);
        return finish(read,result);
    }
    public AiFeedbackStatisticsVO feedbackStatistics(AiOpsQueryReqVO req) {
        var read = prepare(FEEDBACK_QUERY,Kind.FEEDBACK,req,false,true);
        return finish(read,sql(() -> mapper.feedbackStats(read.query())));
    }
    public PageResult<AiFeedbackOpsRespVO> feedbackPage(AiOpsQueryReqVO req) {
        var read = prepare(FEEDBACK_QUERY,Kind.FEEDBACK,req,false,true); var q = read.query();
        var result = snapshot(() -> page(q,() -> mapper.feedbackCount(q),() -> mapper.feedback(q)));
        for (var row : result.getList()) {
            var actor = recheck(read);
            if (!row.equals(sql(() -> mapper.feedbackRow(q,row.getId())))) throw exception(RESOURCE_ACCESS_DENIED);
            if (!canRead(actor,row)) continue;
            String comment = sql(() -> mapper.comment(q,row.getId()));
            if (!validComment(comment)) continue;
            if (canRead(recheck(read),row) && Objects.equals(comment,sql(() -> mapper.comment(q,row.getId())))) {
                row.setComment(comment); row.setCommentAccessStatus("AVAILABLE");
            }
        }
        // Recheck rows and positive comment permissions after the entire page has been prepared.
        for (var row : result.getList()) {
            var actor = recheck(read);
            var current = require(sql(() -> mapper.feedbackRow(q,row.getId())));
            String comment = row.getComment(); String status = row.getCommentAccessStatus();
            row.setComment(null); row.setCommentAccessStatus("RESTRICTED");
            if (!row.equals(current)) throw exception(RESOURCE_ACCESS_DENIED);
            if ("AVAILABLE".equals(status) && canRead(actor,row) && Objects.equals(comment,sql(() -> mapper.comment(q,row.getId())))) {
                row.setComment(comment); row.setCommentAccessStatus("AVAILABLE");
            }
        }
        return finish(read,result);
    }
    private boolean canRead(AiAccessContext actor, AiFeedbackOpsRespVO row) {
        return history.canReadFeedbackComment(actor,row.getSessionId(),row.getUserId(),row.getAgentId(),row.getMessageId());
    }
    private static boolean validComment(String comment) {
        return comment == null || comment.length() <= 1000 && comment.codePoints().noneMatch(c ->
                c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE || Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t');
    }
}
