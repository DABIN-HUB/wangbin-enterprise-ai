package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import java.util.List;

/** Persisted whitelist only. All other operation arguments belong to the revisioned business row.
 * File bytes, names/metadata, URLs, headers, keys and upstream payloads are not task metadata.
 * File SHA-256 binds the request key to the selected file without storing its content.
 */
public record AiKnowledgeTaskMeta(Long knowledgeRevision, Integer documentVersion,
                                  Long fileSize, String fileSha256, Boolean autoParse, Boolean embeddingChange,
                                  List<String> chunkIds, Boolean chunkAvailable, String chunkDigest) {
    public AiKnowledgeTaskMeta(Long knowledgeRevision, Integer documentVersion, Long fileSize, String fileSha256, Boolean autoParse, Boolean embeddingChange) {
        this(knowledgeRevision, documentVersion, fileSize, fileSha256, autoParse, embeddingChange, null, null, null);
    }
    public static AiKnowledgeTaskMeta chunk(long knowledgeRevision, int version, List<String> ids, Boolean available, String digest) {
        return new AiKnowledgeTaskMeta(knowledgeRevision, version, null, null, null, null, List.copyOf(ids), available, digest);
    }
    public AiKnowledgeTaskMeta(Long knowledgeRevision, Integer documentVersion, Long fileSize, String fileSha256, Boolean autoParse) {
        this(knowledgeRevision, documentVersion, fileSize, fileSha256, autoParse, null);
    }
    public static AiKnowledgeTaskMeta dataset(boolean embeddingChange) {
        return new AiKnowledgeTaskMeta(null, null, null, null, null, embeddingChange ? Boolean.TRUE : null);
    }
    public static AiKnowledgeTaskMeta dataset() { return new AiKnowledgeTaskMeta(null, null, null, null, null); }
    public static AiKnowledgeTaskMeta document(long knowledgeRevision, int version) {
        return new AiKnowledgeTaskMeta(knowledgeRevision, version, null, null, null);
    }
}
