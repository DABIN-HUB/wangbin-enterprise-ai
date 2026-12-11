package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto;

public record RagflowRetrievalResponse(java.util.List<RagflowChunkDTO> chunks) { public RagflowRetrievalResponse { chunks = java.util.List.copyOf(chunks); } }
