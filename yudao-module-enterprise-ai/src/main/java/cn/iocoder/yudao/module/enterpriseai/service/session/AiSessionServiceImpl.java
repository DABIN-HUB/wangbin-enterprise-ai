package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDateTime;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.AGENT_USE;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;
import static cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.session.AiSessionMyRespVO.AccessStatus.*;

@Service("enterpriseAiSessionService")
@Validated
public class AiSessionServiceImpl implements AiSessionService {
    @Resource private AiSessionAccess access;
    @Resource private AiSessionMapper sessions;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.session.runtime.AiRoundStore roundStore;

    @Override
    public Long create(AiSessionCreateReqVO req) {
        AiAccessContext initial = access.authorize();
        access.requireAgent(initial, req.agentId());
        return access.transaction(() -> {
            AiAgentDO agent = access.lockAgent(initial, req.agentId());
            AiAccessContext actor = access.refresh(initial);
            access.recheckAgent(actor, agent);
            AiModelDO model = access.requireModel(actor, agent);
            AiSessionDO row = new AiSessionDO();
            row.setTenantId(actor.getTenantId());
            row.setUserId(actor.getUserId());
            row.setAgentId(agent.getId());
            row.setModelId(model.getId());
            row.setTitle("新会话");
            row.setPinned(false);
            row.setRevision(0L);
            row.setCreator(actor.getUserId().toString());
            if (sessions.insert(row) != 1 || row.getId() == null) throw exception(SESSION_REVISION_CONFLICT);
            return row.getId();
        });
    }

    private static PageParam pageParam(int pageNo, int pageSize) {
        if (pageNo < 1 || pageSize < 1 || pageSize > 100) throw exception(SESSION_CONFIG_INVALID);
        PageParam page = new PageParam();
        page.setPageNo(pageNo);
        page.setPageSize(pageSize);
        return page;
    }

    @Override
    public PageResult<AiSessionMyRespVO> myList(Long agentId, int pageNo, int pageSize) {
        AiAccessContext actor = access.authorize();
        PageResult<AiSessionDO> page = sessions.selectPage(pageParam(pageNo, pageSize), sessions.owned(actor.getTenantId(), actor.getUserId())
                .eq("agent_id", agentId).orderByDesc("pinned", "pinned_time", "update_time", "id"));
        AiAccessContext current = access.refresh(actor);
        return new PageResult<>(page.getList().stream().map(row -> project(current, row)).toList(), page.getTotal());
    }

    @Override
    public List<AiSessionMyRespVO> myRecentList(int limit) {
        if (limit < 1 || limit > 20) throw exception(SESSION_CONFIG_INVALID);
        AiAccessContext actor = access.refresh(access.authorize());
        Set<Long> visible = recentAgentIds(actor);
        List<AiSessionMyRespVO> result = recentRows(actor, visible, limit).stream().map(row -> {
            AiSessionMyRespVO projected = project(actor, row);
            if (projected.accessStatus() != AVAILABLE || !projected.canSend() || !visible.contains(projected.agentId()))
                throw exception(SESSION_REVISION_CONFLICT);
            return projected;
        }).toList();

        AiAccessContext current = access.refresh(actor);
        if (!visible.equals(recentAgentIds(current))) throw exception(SESSION_REVISION_CONFLICT);
        // Re-read the bounded ordered rows; a changed/deleted session must not leave stale metadata in the response.
        List<AiSessionMyRespVO> checked = recentRows(current, visible, limit).stream()
                .map(row -> available(row, true)).toList();
        if (!result.equals(checked)) throw exception(SESSION_REVISION_CONFLICT);
        return result;
    }

    private Set<Long> recentAgentIds(AiAccessContext actor) {
        if (!access.hasFunction(actor, AGENT_USE)) throw exception(RESOURCE_ACCESS_DENIED);
        return access.usableAgentIds(actor);
    }

    private List<AiSessionDO> recentRows(AiAccessContext actor, Set<Long> visible, int limit) {
        if (visible.isEmpty()) return List.of();
        return sessions.selectList(sessions.owned(actor.getTenantId(), actor.getUserId())
                .in("agent_id", visible).orderByDesc("update_time", "id").last("LIMIT " + limit));
    }

    @Override
    public PageResult<AiSessionMyRespVO> unavailablePage(int pageNo, int pageSize) {
        AiAccessContext actor = access.authorize();
        // Exclude exactly the assistants in the employee directory before DB count/page.
        // A model-unavailable assistant can be missing from that directory while metadata is still readable.
        Set<Long> visible = access.usableAgentIds(actor);
        QueryWrapper<AiSessionDO> query = sessions.owned(actor.getTenantId(), actor.getUserId());
        if (!visible.isEmpty()) query.notIn("agent_id", visible);
        PageResult<AiSessionDO> page = sessions.selectPage(pageParam(pageNo, pageSize), query.orderByDesc("update_time", "id"));
        AiAccessContext current = access.refresh(actor);
        List<AiSessionMyRespVO> rows = page.getList().stream().map(row -> {
            AiSessionMyRespVO projected = project(current, row);
            if (projected.canSend()) throw exception(SESSION_REVISION_CONFLICT);
            return projected;
        }).toList();
        // Never return a mixed page/count from a directory whose access set changed during pagination/projection.
        if (!visible.equals(access.usableAgentIds(access.refresh(current)))) throw exception(SESSION_REVISION_CONFLICT);
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    public AiSessionMyRespVO get(Long id) {
        AiAccessContext actor = access.authorize();
        return project(access.refresh(actor), access.owned(actor, id, false));
    }

    private static AiSessionMyRespVO restricted(AiSessionDO row) {
        return new AiSessionMyRespVO(row.getId(), null, "不可用会话", null, null, null, null,
                row.getCreateTime(), row.getUpdateTime(), RESTRICTED, false, false, true);
    }

    private AiSessionMyRespVO project(AiAccessContext actor, AiSessionDO row) {
        actor = access.refresh(actor);
        AiSessionDO latest = access.owned(actor, row.getId(), false);
        AiAgentDO agent = access.visibleAgent(actor, latest.getAgentId());
        if (agent == null) return restricted(latest);
        boolean canSend;
        try { canSend = access.usableModel(actor, agent) != null; }
        catch (ServiceException ex) { canSend = false; }
        AiAccessContext current = access.refresh(actor);
        // Recheck ownership and authorization after model/strategy reads; do not project old metadata.
        latest = access.owned(current, row.getId(), false);
        AiAgentDO checked = access.visibleAgent(current, latest.getAgentId());
        if (checked == null) return restricted(latest);
        boolean sameAgentRevision = Objects.equals(agent.getRevision(), checked.getRevision());
        return available(latest, canSend && sameAgentRevision);
    }

    private static AiSessionMyRespVO available(AiSessionDO latest, boolean canSend) {
        return new AiSessionMyRespVO(latest.getId(), latest.getAgentId(), latest.getTitle(), latest.getPinned(), latest.getPinnedTime(),
                latest.getRevision(), latest.getModelId(), latest.getCreateTime(), latest.getUpdateTime(), AVAILABLE,
                canSend, writableRevision(latest.getRevision()), true);
    }

    private static boolean writableRevision(Long revision) { return revision != null && revision >= 0 && revision < Long.MAX_VALUE; }

    private static String title(String value) {
        if (value == null) return null;
        String title = value.strip();
        if (title.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))
                || title.length() > 50 || title.codePoints().anyMatch(c -> Character.isISOControl(c)
                || c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE
                || Character.getType(c) == Character.LINE_SEPARATOR || Character.getType(c) == Character.PARAGRAPH_SEPARATOR))
            throw exception(SESSION_CONFIG_INVALID);
        return title;
    }

    @Override
    public void update(AiSessionUpdateReqVO req) {
        String title = title(req.title());
        if (title == null && req.pinned() == null) throw exception(SESSION_CONFIG_INVALID);
        AiAccessContext initial = access.authorize();
        AiSessionDO hint = access.owned(initial, req.id(), false);
        access.requireAgent(initial, hint.getAgentId());
        access.transaction(() -> {
            AiAgentDO agent = access.lockAgent(initial, hint.getAgentId());
            AiSessionDO row = access.owned(initial, req.id(), true);
            AiAccessContext actor = access.refresh(initial);
            if (!Objects.equals(row.getAgentId(), agent.getId())) throw exception(SESSION_REVISION_CONFLICT);
            access.recheckAgent(actor, agent);
            if (!writableRevision(row.getRevision()) || !Objects.equals(row.getRevision(), req.revision())) throw exception(SESSION_REVISION_CONFLICT);
            boolean titleChanged = title != null && !Objects.equals(title, row.getTitle());
            boolean pinnedChanged = req.pinned() != null && !Objects.equals(req.pinned(), row.getPinned());
            if (!titleChanged && !pinnedChanged) return null;
            LocalDateTime now = LocalDateTime.now();
            UpdateWrapper<AiSessionDO> update = sessions.exact(row).set("revision", row.getRevision() + 1)
                    .set("updater", actor.getUserId().toString()).set("update_time", now);
            if (titleChanged) update.set("title", title);
            if (pinnedChanged) update.set("pinned", req.pinned()).set("pinned_time", req.pinned() ? now : null);
            if (sessions.update(null, update) != 1) throw exception(SESSION_REVISION_CONFLICT);
            return null;
        });
    }

    @Override
    public void delete(Long id) {
        AiAccessContext initial = access.authorize();
        access.transaction(() -> {
            // Cleanup is ownership-only; do not require or lock a possibly deleted agent. Never acquire agent after session.
            AiSessionDO row = access.owned(initial, id, true);
            AiAccessContext actor = access.refresh(initial);
            LocalDateTime now = LocalDateTime.now();
            roundStore.stopDeleted(row);
            // Persist logical hide, retaining all message/source/request/feedback history.
            if (sessions.update(null, sessions.exact(row).set("deleted", true).set("updater", actor.getUserId().toString())
                    .set("update_time", now)) != 1) throw exception(SESSION_REVISION_CONFLICT);
            return null;
        });
    }
}
