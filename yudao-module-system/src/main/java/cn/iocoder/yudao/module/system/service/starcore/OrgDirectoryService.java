package cn.iocoder.yudao.module.system.service.starcore;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.system.dal.dataobject.starcore.OrgHistoryDO;
import cn.iocoder.yudao.module.system.dal.dataobject.starcore.OrgNodeDO;
import cn.iocoder.yudao.module.system.dal.dataobject.starcore.OrgStewardDO;
import cn.iocoder.yudao.module.system.dal.mysql.starcore.OrgHistoryMapper;
import cn.iocoder.yudao.module.system.dal.mysql.starcore.OrgNodeMapper;
import cn.iocoder.yudao.module.system.dal.mysql.starcore.OrgStewardMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;

/** 组织目录管理不是企业业务授权；不读取或写入成员、知识、角色或共享记录。 */
@Service
@RequiredArgsConstructor
public class OrgDirectoryService {
    private final DirectoryIdentity identity;
    private final OrgNodeMapper nodes;
    private final OrgStewardMapper stewards;
    private final OrgHistoryMapper history;

    public enum Kind { GROUP, ENTERPRISE }
    public record Node(String id, String type, String name, String groupId, boolean enabled, int version) {}
    public record Change(String action, String fromGroupId, String toGroupId, String reason, String changedAt) {}

    @Transactional(readOnly = true)
    public PageResult<Node> page(Kind type, String name, String groupId, PageParam page) {
        var actor = identity.current();
        if (groupId != null) {
            if (type != Kind.ENTERPRISE || !Kind.GROUP.name().equals(owned(actor, groupId, false).getKind())) {
                throw new ServiceException(BAD_REQUEST);
            }
        }
        var query = new MPJLambdaWrapper<OrgNodeDO>().selectAll(OrgNodeDO.class)
                .innerJoin(OrgStewardDO.class, OrgStewardDO::getNodeId, OrgNodeDO::getId)
                .eq(OrgNodeDO::getDeleted, false).eq(OrgStewardDO::getDeleted, false)
                .eq(OrgNodeDO::getTenantId, actor.tenantId()).eq(OrgStewardDO::getTenantId, actor.tenantId())
                .eq(OrgStewardDO::getUserId, actor.userId()).eq(OrgNodeDO::getKind, type.name())
                .eq(groupId != null, OrgNodeDO::getGroupId, groupId)
                .like(name != null && !name.isBlank(), OrgNodeDO::getName, name == null ? null : name.strip())
                .orderByAsc(OrgNodeDO::getName, OrgNodeDO::getId);
        var result = nodes.selectJoinPage(page, OrgNodeDO.class, query);
        return new PageResult<>(result.getList().stream().map(n -> new Node(n.getId(), n.getKind(), n.getName(),
                n.getGroupId(), n.getEnabled(), n.getRevision())).toList(), result.getTotal());
    }

    @Transactional(readOnly = true)
    public PageResult<Change> history(String id, PageParam page) {
        var actor = identity.current();
        owned(actor, id, false);
        var result = history.selectPage(page, Wrappers.<OrgHistoryDO>lambdaQuery().eq(OrgHistoryDO::getTenantId, actor.tenantId())
                .eq(OrgHistoryDO::getNodeId, id).orderByDesc(OrgHistoryDO::getRevision));
        return new PageResult<>(result.getList().stream().map(h -> new Change(h.getAction(), h.getFromGroupId(),
                h.getToGroupId(), h.getReason(), h.getCreateTime().toString())).toList(), result.getTotal());
    }

    @Transactional(rollbackFor = Exception.class)
    public String create(Kind kind, String name) {
        var actor = identity.current();
        String id = UUID.randomUUID().toString();
        var node = new OrgNodeDO();
        node.setTenantId(actor.tenantId()); node.setId(id); node.setKind(kind.name());
        node.setName(name.strip()); node.setEnabled(true); node.setRevision(1);
        nodes.insert(node);
        var grant = new OrgStewardDO();
        grant.setTenantId(actor.tenantId()); grant.setNodeId(id); grant.setUserId(actor.userId());
        stewards.insert(grant);
        record(node, "CREATE", null, null, null);
        return id;
    }

    // READ_COMMITTED 使等待集团行锁之后的关联检查能看到刚提交的调整；所有关联变更均锁定集团。
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void affiliate(String enterpriseId, String groupId, int version, String reason) {
        var actor = identity.current();
        var node = owned(actor, enterpriseId, true);
        if (!Kind.ENTERPRISE.name().equals(node.getKind()) || !node.getEnabled()) throw new ServiceException(BAD_REQUEST);
        checkVersion(node, version);
        String old = node.getGroupId();
        var groupLocks = new TreeSet<String>();
        if (old != null) groupLocks.add(old);
        if (groupId != null) groupLocks.add(groupId);
        for (String id : groupLocks) {
            var group = owned(actor, id, true);
            if (!Kind.GROUP.name().equals(group.getKind()) || !group.getEnabled()) throw new ServiceException(BAD_REQUEST);
        }
        if (Objects.equals(old, groupId)) return;
        var update = Wrappers.<OrgNodeDO>lambdaUpdate().eq(OrgNodeDO::getId, node.getId())
                .eq(OrgNodeDO::getTenantId, actor.tenantId()).eq(OrgNodeDO::getRevision, version)
                .set(OrgNodeDO::getGroupId, groupId).set(OrgNodeDO::getRevision, version + 1)
                .set(OrgNodeDO::getUpdater, Long.toString(actor.userId()));
        if (nodes.update(null, update) != 1) throw conflict();
        node.setRevision(version + 1);
        record(node, "AFFILIATION", old, groupId, reason.strip());
    }

    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void disable(String id, int version, String reason) {
        var actor = identity.current();
        var node = owned(actor, id, true);
        checkVersion(node, version);
        if (!node.getEnabled()) return;
        if (Kind.GROUP.name().equals(node.getKind()) && nodes.selectCount(Wrappers.<OrgNodeDO>lambdaQuery()
                .eq(OrgNodeDO::getTenantId, actor.tenantId()).eq(OrgNodeDO::getGroupId, id)
                .eq(OrgNodeDO::getEnabled, true)) > 0) {
            throw new ServiceException(409, "集团仍有有效企业，请先调整归属");
        }
        var update = Wrappers.<OrgNodeDO>lambdaUpdate().eq(OrgNodeDO::getTenantId, actor.tenantId())
                .eq(OrgNodeDO::getId, id).eq(OrgNodeDO::getRevision, version)
                .set(OrgNodeDO::getEnabled, false).set(OrgNodeDO::getRevision, version + 1)
                .set(OrgNodeDO::getUpdater, Long.toString(actor.userId()));
        if (nodes.update(null, update) != 1) throw conflict();
        node.setRevision(version + 1);
        record(node, "DISABLE", node.getGroupId(), node.getGroupId(), reason.strip());
    }

    private OrgNodeDO owned(DirectoryIdentity.Actor actor, String id, boolean lock) {
        var grant = Wrappers.<OrgStewardDO>lambdaQuery().eq(OrgStewardDO::getTenantId, actor.tenantId())
                .eq(OrgStewardDO::getNodeId, id).eq(OrgStewardDO::getUserId, actor.userId());
        if (lock) grant.last("FOR UPDATE");
        if (stewards.selectOne(grant) == null) throw new ServiceException(FORBIDDEN);
        var row = Wrappers.<OrgNodeDO>lambdaQuery().eq(OrgNodeDO::getTenantId, actor.tenantId()).eq(OrgNodeDO::getId, id);
        if (lock) row.last("FOR UPDATE");
        var node = nodes.selectOne(row);
        if (node == null) throw new ServiceException(FORBIDDEN);
        return node;
    }

    private void record(OrgNodeDO node, String action, String from, String to, String reason) {
        var event = new OrgHistoryDO();
        event.setTenantId(node.getTenantId()); event.setNodeId(node.getId()); event.setAction(action);
        event.setFromGroupId(from); event.setToGroupId(to); event.setReason(reason); event.setRevision(node.getRevision());
        history.insert(event);
    }

    private static void checkVersion(OrgNodeDO node, int version) {
        if (!Objects.equals(node.getRevision(), version)) throw conflict();
    }

    private static ServiceException conflict() { return new ServiceException(409, "目录已变更，请刷新后重新操作"); }
}
