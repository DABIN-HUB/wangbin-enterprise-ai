package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import java.util.List;

public record AiKnowledgeParserOptionsRespVO(String apiVersion, List<String> supportedParsers,
        RagflowRetrievalConfig defaultRetrievalConfig, ParserFields parserFields, Limits limits,
        String embeddingFormat, String rerankMode) {
    public record ParserFields(General general) {}
    public record General(String componentKey, Range chunkTokenSize, Delimiters delimiters, ParentChild parentChild) {}
    public record Range(int min, int max) {}
    public record Delimiters(int maxItems, int maxLength) {}
    public record ParentChild(boolean supported, int maxDelimiterLength) {}
    public record Limits(int topKMin, int topKMax, int candidateCountMax, int maxEvidenceCharsMax, int rerankModelMaxLength) {}
}
