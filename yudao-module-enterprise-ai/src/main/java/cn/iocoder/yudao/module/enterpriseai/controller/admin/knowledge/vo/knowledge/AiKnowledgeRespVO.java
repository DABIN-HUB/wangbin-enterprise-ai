package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record AiKnowledgeRespVO(Long id, String name, String description, String avatar,
        Long ownerDeptId, String ownerDeptName, Long userId, String userName, String category,
        List<String> tags, String embeddingModel, String parserType, Map<String, Object> parserConfig,
        RagflowRetrievalConfig retrievalConfig, Integer status, String syncStatus, String syncError,
        Long revision, long documentCount, long chunkCount, Set<String> capabilities,
        boolean configAvailable, LocalDateTime createTime, LocalDateTime updateTime) {}
