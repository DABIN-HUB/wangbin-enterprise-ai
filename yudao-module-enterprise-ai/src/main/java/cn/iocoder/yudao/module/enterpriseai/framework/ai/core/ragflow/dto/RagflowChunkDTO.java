package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto;

public record RagflowChunkDTO(String id, String datasetId, String documentId, String content, Boolean available, java.math.BigDecimal similarity, java.util.List<String> keywords) {
    public RagflowChunkDTO(String id, String datasetId, String documentId, String content, Boolean available, java.math.BigDecimal similarity) {
        this(id, datasetId, documentId, content, available, similarity, null);
    }
}
