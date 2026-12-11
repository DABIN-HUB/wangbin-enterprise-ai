package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto;

public record RagflowDatasetDTO(String id, String tenantId, String permission, String name, String embeddingModel, String parserId,
                                Integer documentCount, Integer chunkCount) {
    public RagflowDatasetDTO(String id, String tenantId, String permission, String name, String embeddingModel, String parserId) {
        this(id, tenantId, permission, name, embeddingModel, parserId, null, null);
    }
}
