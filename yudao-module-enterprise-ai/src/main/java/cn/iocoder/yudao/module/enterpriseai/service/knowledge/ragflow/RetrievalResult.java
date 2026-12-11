package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import java.util.List;
import java.util.ArrayList;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;

public record RetrievalResult(String query, Status status, List<KnowledgeHit> hits,
                              List<KnowledgeResult> knowledgeResults, boolean limited) {
    public RetrievalResult { hits = List.copyOf(hits); knowledgeResults = List.copyOf(knowledgeResults); }
    public enum Status { SUCCESS, NO_HIT, EMPTY_SCOPE, PARTIAL, UPSTREAM_ERROR }
    public record KnowledgeResult(Long knowledgeId, String knowledgeName, Status status, int hitCount, String errorCode) {}
    public List<AiEvidence> evidence() {
        List<AiEvidence> evidence = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) evidence.add(hits.get(i).evidence(i + 1));
        return List.copyOf(evidence);
    }
}
