package cn.iocoder.yudao.module.enterpriseai.job.knowledge;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.AiKnowledgeTaskService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component("enterpriseAiRagflowTaskSyncJob")
public class AiRagflowTaskSyncJob implements JobHandler {
    @Resource private AiKnowledgeTaskService taskService;
    @Value("${yudao.tenant.enable:true}") private boolean tenantEnabled;

    @Override
    @TenantJob
    public String execute(String param) {
        // TenantJobAspect exists only in tenant-enabled deployments. Single-enterprise mode executes exactly once.
        try {
            return tenantEnabled ? taskService.sync() : TenantUtils.execute(0L, taskService::sync);
        } catch (RuntimeException ex) {
            // The framework records thrown messages in job logs. Never propagate raw SQL/remote messages.
            throw new IllegalStateException("RAGFlow task sync unavailable");
        }
    }
}
