package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto;

import java.util.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
/** One authorized group; the embedding model must be identical across all mapped datasets. */
public record RagflowRetrievalRequest(String question, String embeddingModel, Map<String, Set<String>> allowedDocuments,
                                      RagflowRetrievalConfig config) {
    public RagflowRetrievalRequest {
        Map<String, Set<String>> copy = new LinkedHashMap<>();
        allowedDocuments.forEach((k,v) -> copy.put(k, Set.copyOf(v)));
        allowedDocuments = Map.copyOf(copy);
    }
}
