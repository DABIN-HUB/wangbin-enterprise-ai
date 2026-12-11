package cn.iocoder.yudao.module.enterpriseai.service.session.runtime;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiModelProviderMapper;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelFactoryImpl.ModelIdentity;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionAccess;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService.PlanningRound;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import java.util.Objects;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

@Component
public class AiRoundModelGuard {
    @Resource private AiModelProviderMapper providers;
    @Resource private AiSessionAccess access;
    private Long revision(Long tenant, Long id) {
        var row = providers.selectOne(new QueryWrapper<AiModelProviderDO>().select("id", "revision")
                .eq("tenant_id", tenant).eq("id", id).eq("status", 0));
        if (row == null || row.getRevision() == null) throw exception(RESOURCE_NOT_AVAILABLE);
        return row.getRevision();
    }
    public void capture(AiSessionMessageDO row, AiModelDO model) {
        if (model.getRevision() == null || model.getRevision() < 0) throw exception(MODEL_CONFIG_INVALID);
        row.setProviderRevision(revision(row.getTenantId(), model.getProviderId()));
        row.setModelSignature(JsonUtils.toJsonString(ModelIdentity.of(model)));
    }
    public ModelIdentity verify(PlanningRound round) {
        return verify(round.actor(), round.agent(), round.message());
    }
    public ModelIdentity verify(cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext actor,
            cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO agent, AiSessionMessageDO row) {
        var model = access.requireModel(actor, agent);
        var identity = ModelIdentity.of(model);
        if (!Objects.equals(row.getModelSignature(), JsonUtils.toJsonString(identity))
                || !Objects.equals(row.getProviderRevision(), revision(row.getTenantId(), model.getProviderId())))
            throw exception(SESSION_REVISION_CONFLICT);
        return identity;
    }
}
