package cn.iocoder.yudao.module.enterpriseai.framework.web.config;

import cn.iocoder.yudao.framework.swagger.config.YudaoSwaggerAutoConfiguration;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 企业 AI 模块的 Web 配置，独立于原 AI 模块。
 */
@Configuration(proxyBeanMethods = false)
public class EnterpriseAiWebConfiguration {

    @Bean
    public GroupedOpenApi enterpriseAiGroupedOpenApi() {
        return YudaoSwaggerAutoConfiguration.buildGroupedOpenApi("enterprise-ai");
    }

}
