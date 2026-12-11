package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.AiSessionMapper;
import cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentService;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import jakarta.annotation.Resource;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.*;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Supplier;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.USE;

/** Shared owner/authorization boundary and short READ COMMITTED write transactions. */
@Component
public class AiSessionAccess {
    @Resource private AiAccessPolicyService policy;
    @Resource private AiAgentMapper agents;
    @Resource private AiAgentService agentService;
    @Resource private AiSessionMapper sessions;
    @Resource private PlatformTransactionManager transactionManager;
    @Resource private SqlSessionTemplate sqlSessionTemplate;

    public AiAccessContext authorize() {
        AiAccessContext actor = policy.context();
        policy.requireFunction(actor, SESSION_USE);
        return actor;
    }
    public AiAccessContext refresh(AiAccessContext initial) {
        // READ COMMITTED alone does not invalidate the MyBatis first-level session cache.
        if (TransactionSynchronizationManager.isActualTransactionActive()) sqlSessionTemplate.clearCache();
        var login=cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUser();
        if(login!=null) {
            if(login.getExpiresTime()!=null && !java.time.LocalDateTime.now().isBefore(login.getExpiresTime()))
                throw exception(RESOURCE_ACCESS_DENIED);
            login.setContext(null);
        }
        AiAccessContext current = policy.context(initial.getUserId());
        if (!Objects.equals(initial.getTenantId(), current.getTenantId()) || !Objects.equals(initial.getUserId(), current.getUserId()))
            throw exception(RESOURCE_ACCESS_DENIED);
        if (login != null) {
            var info = new java.util.HashMap<String, String>(login.getInfo() == null ? java.util.Map.of() : login.getInfo());
            info.remove(cn.iocoder.yudao.framework.security.core.LoginUser.INFO_KEY_DEPT_ID);
            if (current.getDeptId() != null) info.put(cn.iocoder.yudao.framework.security.core.LoginUser.INFO_KEY_DEPT_ID, current.getDeptId().toString());
            login.setInfo(info);
        }
        policy.requireFunction(current, SESSION_USE);
        return current;
    }
    public boolean hasFunction(AiAccessContext actor, String permission) {
        try { policy.requireFunction(actor, permission); return true; }
        catch (ServiceException ex) { return false; }
    }
    public AiSessionDO owned(AiAccessContext actor, Long id, boolean lock) {
        if (id == null || id <= 0) throw exception(RESOURCE_ACCESS_DENIED);
        AiSessionDO row = sessions.findOwned(actor.getTenantId(), actor.getUserId(), id, lock);
        if (row == null) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    public AiAgentDO requireAgent(AiAccessContext actor, Long agentId) {
        policy.requireFunction(actor, AGENT_USE);
        return policy.requireAgent(actor, agentId, USE);
    }
    public AiAgentDO visibleAgent(AiAccessContext actor, Long agentId) {
        try { return requireAgent(actor, agentId); }
        catch (ServiceException ex) { return null; }
    }
    public AiAgentDO lockAgent(AiAccessContext initial, Long agentId) {
        AiAgentDO agent = agents.lockAgent(initial.getTenantId(), agentId);
        if (agent == null || !Objects.equals(agent.getStatus(), 0) || agent.getRevision() == null || agent.getRevision() < 0)
            throw exception(RESOURCE_ACCESS_DENIED);
        return agent;
    }
    public void recheckAgent(AiAccessContext actor, AiAgentDO locked) {
        AiAgentDO current = requireAgent(actor, locked.getId());
        if (!Objects.equals(current.getRevision(), locked.getRevision())) throw exception(SESSION_REVISION_CONFLICT);
    }
    Set<Long> usableAgentIds(AiAccessContext actor) {
        // Same employee directory eligibility as T17 (including the currently available model/strategy).
        return hasFunction(actor, AGENT_USE) ? agentService.myList().stream()
                .map(row -> row.id()).collect(Collectors.toUnmodifiableSet()) : Set.of();
    }
    AiModelDO usableModel(AiAccessContext actor, AiAgentDO agent) {
        return agentService.usableModel(actor, agent);
    }
    public AiModelDO requireModel(AiAccessContext actor, AiAgentDO agent) {
        AiModelDO model = usableModel(actor, agent);
        if (model == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return model;
    }
    public <T> T transaction(Supplier<T> work) {
        // Never return an admission receipt before commit or inherit an old authorization snapshot.
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(SESSION_REVISION_CONFLICT);
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        try { return template.execute(status -> work.get()); }
        catch (DuplicateKeyException | ConcurrencyFailureException ex) { throw exception(SESSION_REVISION_CONFLICT); }
    }
}
