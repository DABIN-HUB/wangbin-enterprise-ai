package cn.iocoder.yudao.module.enterpriseai.service.session;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope;
import java.util.*;

/** Credential-free T20 snapshot. Arrays preserve binding/document order even in MySQL binary JSON. */
public record AiAcceptedRetrievalScope(Long tenantId, Long userId, Long agentId, Long agentRevision,
                                       List<Library> libraries) {
    public AiAcceptedRetrievalScope { libraries = List.copyOf(libraries); }

    public record Library(Long knowledgeId, Long configId, Long configRevision, Long knowledgeRevision,
                          Long bindingId, String name, String remoteDatasetId, String embeddingModel,
                          RagflowRetrievalConfig retrievalConfig, List<Document> documents, boolean moreDocuments) {
        public Library { documents = List.copyOf(documents); }
    }
    public record Document(Long documentId, RetrievalScope.DocumentScope scope) {}

    public static AiAcceptedRetrievalScope from(RetrievalScope scope) {
        return new AiAcceptedRetrievalScope(scope.tenantId(), scope.userId(), scope.agentId(), scope.agentRevision(),
                scope.knowledges().entrySet().stream().map(e -> {
                    var kb = e.getValue();
                    return new Library(e.getKey(), kb.configId(), kb.configRevision(), kb.knowledgeRevision(),
                            kb.bindingId(), kb.name(), kb.remoteDatasetId(), kb.embeddingModel(), kb.retrievalConfig(),
                            kb.documents().entrySet().stream().map(doc -> new Document(doc.getKey(), doc.getValue())).toList(),
                            kb.moreDocuments());
                }).toList());
    }

    public RetrievalScope toScope() {
        Map<Long, RetrievalScope.KnowledgeScope> knowledges = new LinkedHashMap<>();
        for (Library kb : libraries) {
            Map<Long, RetrievalScope.DocumentScope> documents = new LinkedHashMap<>();
            for (Document doc : kb.documents()) {
                if (documents.put(doc.documentId(), Objects.requireNonNull(doc.scope())) != null)
                    throw new IllegalArgumentException("Duplicate document scope");
            }
            if (knowledges.put(kb.knowledgeId(), new RetrievalScope.KnowledgeScope(kb.configId(), kb.configRevision(),
                    kb.knowledgeRevision(), kb.bindingId(), kb.name(), kb.remoteDatasetId(), kb.embeddingModel(),
                    kb.retrievalConfig(), documents, kb.moreDocuments())) != null)
                throw new IllegalArgumentException("Duplicate knowledge scope");
        }
        return new RetrievalScope(tenantId, userId, agentId, agentRevision, knowledges);
    }
}
