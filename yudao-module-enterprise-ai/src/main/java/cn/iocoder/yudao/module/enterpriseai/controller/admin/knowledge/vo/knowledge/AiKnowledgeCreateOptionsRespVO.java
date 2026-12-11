package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import java.util.List;

public record AiKnowledgeCreateOptionsRespVO(String apiVersion, List<String> supportedParsers,
        RagflowRetrievalConfig defaultRetrievalConfig, boolean configAvailable, Long defaultOwnerDeptId) {}
