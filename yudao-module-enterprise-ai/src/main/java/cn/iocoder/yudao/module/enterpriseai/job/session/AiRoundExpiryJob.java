package cn.iocoder.yudao.module.enterpriseai.job.session;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.enterpriseai.service.session.runtime.AiRoundStore;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component("enterpriseAiRoundExpiryJob")
public class AiRoundExpiryJob implements JobHandler {
    @Resource private AiRoundStore store;
    @Value("${yudao.tenant.enable:true}") private boolean tenantEnabled;
    @Override @TenantJob
    public String execute(String param) {
        try { return "Expired rounds checked: " + (tenantEnabled ? store.expire(TenantContextHolder.getRequiredTenantId())
                : TenantUtils.execute(0L, () -> store.expire(0L))); }
        catch(RuntimeException ex) { throw new IllegalStateException("Round expiry cleanup unavailable"); }
    }
}
