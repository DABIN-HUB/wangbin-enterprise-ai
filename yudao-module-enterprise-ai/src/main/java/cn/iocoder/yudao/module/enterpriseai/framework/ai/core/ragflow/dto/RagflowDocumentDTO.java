package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto;

public record RagflowDocumentDTO(String id, String datasetId, String name, String parseStatus, java.math.BigDecimal progress, Integer chunkCount, Long size, Boolean enabled) {}
