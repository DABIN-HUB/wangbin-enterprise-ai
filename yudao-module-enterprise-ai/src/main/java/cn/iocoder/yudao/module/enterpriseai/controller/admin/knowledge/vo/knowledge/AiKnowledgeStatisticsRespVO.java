package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

/** Local registered documents/chunks only, not a live RAGFlow index measurement. */
public record AiKnowledgeStatisticsRespVO(Long knowledgeId, long documentCount, long successCount,
        long parsingCount, long failedCount, long pendingCount, long cancelledCount, long unknownCount, long chunkCount) {
    public static AiKnowledgeStatisticsRespVO empty(Long knowledgeId) {
        return new AiKnowledgeStatisticsRespVO(knowledgeId, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
