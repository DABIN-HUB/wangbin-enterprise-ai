package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.DependencyRef;
import java.math.BigDecimal;
import java.util.Set;

/** Internal verified hit with exact version/revision and remote identity, never serialized directly to clients. */
public record KnowledgeHit(Long knowledgeId, String knowledgeName, Long documentId, String documentName,
        Integer documentVersion, Long documentRevision, Long configId, String remoteDocumentId, String remoteChunkId,
        String excerpt, BigDecimal score, boolean truncated) {
    public record Key(Long configId, String remoteDocumentId, String remoteChunkId, Integer version) {}
    public Key key() { return new Key(configId, remoteDocumentId, remoteChunkId, documentVersion); }
    public KnowledgeHit bounded(int chars) {
        if (excerpt.length() <= chars) return this;
        int end = chars;
        if (end > 0 && Character.isHighSurrogate(excerpt.charAt(end - 1))) end--;
        return new KnowledgeHit(knowledgeId, knowledgeName, documentId, documentName, documentVersion, documentRevision,
                configId, remoteDocumentId, remoteChunkId, excerpt.substring(0, end), score, true);
    }
    public AiEvidence evidence(int refNo) {
        return new AiEvidence(AiEvidence.SourceType.KNOWLEDGE, refNo, knowledgeId, documentId, documentVersion,
                remoteChunkId, null, documentName, excerpt, score, null,
                Set.of(new DependencyRef(DependencyRef.Kind.KNOWLEDGE, knowledgeId, documentId, documentVersion, null)));
    }
}
