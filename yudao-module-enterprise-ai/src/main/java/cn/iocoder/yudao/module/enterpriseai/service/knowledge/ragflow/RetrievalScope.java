package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.RETRIEVAL_SCOPE_INVALID;

/** Credential-free, immutable accepted local scope. Empty document maps never mean all documents. */
public record RetrievalScope(Long tenantId, Long userId, Long agentId, Long agentRevision,
                             Map<Long, KnowledgeScope> knowledges) {
    public RetrievalScope {
        if (tenantId == null || tenantId < 0 || userId == null || userId <= 0
                || (agentId == null) != (agentRevision == null)
                || agentId != null && (agentId <= 0 || agentRevision < 0)) throw exception(RETRIEVAL_SCOPE_INVALID);
        knowledges = Collections.unmodifiableMap(new LinkedHashMap<>(knowledges));
        if (knowledges.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getKey() <= 0 || e.getValue() == null))
            throw exception(RETRIEVAL_SCOPE_INVALID);
    }
    public record KnowledgeScope(Long configId, Long configRevision, Long knowledgeRevision, Long bindingId,
                                 String name, String remoteDatasetId, String embeddingModel,
                                 RagflowRetrievalConfig retrievalConfig, Map<Long, DocumentScope> documents,
                                 boolean moreDocuments) {
        public KnowledgeScope {
            if (configId == null || configId <= 0 || configRevision == null || configRevision < 0
                    || knowledgeRevision == null || knowledgeRevision < 0 || name == null
                    || remoteDatasetId == null || !remoteDatasetId.matches("[A-Za-z0-9_-]{1,128}")
                    || embeddingModel == null || embeddingModel.isBlank() || retrievalConfig == null || !retrievalConfig.complete())
                throw exception(RETRIEVAL_SCOPE_INVALID);
            documents = Collections.unmodifiableMap(new LinkedHashMap<>(documents));
            if (documents.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getKey() <= 0 || e.getValue() == null)
                    || documents.values().stream().map(DocumentScope::remoteDocumentId).distinct().count() != documents.size())
                throw exception(RETRIEVAL_SCOPE_INVALID);
        }
        public boolean hasReadyDocuments() { return moreDocuments || !documents.isEmpty(); }
        public KnowledgeScope withDocuments(Map<Long, DocumentScope> docs, boolean more) {
            return new KnowledgeScope(configId, configRevision, knowledgeRevision, bindingId, name,
                    remoteDatasetId, embeddingModel, retrievalConfig, docs, more);
        }
    }
    public record DocumentScope(String remoteDocumentId, Integer version, Long revision, String name) {
        public DocumentScope {
            if (remoteDocumentId == null || !remoteDocumentId.matches("[A-Za-z0-9_-]{1,128}")
                    || version == null || version < 1 || revision == null || revision < 0 || name == null)
                throw exception(RETRIEVAL_SCOPE_INVALID);
        }
    }

    /** A callback may only narrow the already accepted order and mappings. */
    public RetrievalScope narrow(List<Long> selectedIds) {
        if (selectedIds == null) return this;
        if (selectedIds.size() > 100 || selectedIds.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(selectedIds).size() != selectedIds.size() || !knowledges.keySet().containsAll(selectedIds)) {
            throw exception(RETRIEVAL_SCOPE_INVALID);
        }
        Map<Long, KnowledgeScope> selected = new LinkedHashMap<>();
        knowledges.forEach((id, scope) -> { if (selectedIds.contains(id)) selected.put(id, scope); });
        return new RetrievalScope(tenantId, userId, agentId, agentRevision, selected);
    }
}
