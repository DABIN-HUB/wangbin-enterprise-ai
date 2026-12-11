package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

/** Only bounded local source summaries. No upstream identifiers, totals or errors. */
public record RetrievalSearchRespVO(String query, RetrievalResult.Status status, List<Hit> hits,
        List<RetrievalResult.KnowledgeResult> knowledgeResults, boolean limited) {
    public record Hit(int refNo, Long knowledgeId, String knowledgeName, Long documentId, String documentName,
                      Integer documentVersion, String excerpt, BigDecimal score, boolean truncated) {}
    public static RetrievalSearchRespVO from(RetrievalResult result) {
        List<Hit> hits = new ArrayList<>();
        for (KnowledgeHit hit : result.hits()) hits.add(new Hit(hits.size()+1, hit.knowledgeId(), hit.knowledgeName(),
                hit.documentId(), hit.documentName(), hit.documentVersion(), hit.excerpt(), hit.score(), hit.truncated()));
        return new RetrievalSearchRespVO(result.query(), result.status(), List.copyOf(hits), result.knowledgeResults(), result.limited());
    }
    public record DirectoryItem(Long id, String name, Integer topK, boolean hasReadyDocuments) {}
}
