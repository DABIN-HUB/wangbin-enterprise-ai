package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;
import java.util.Set;

public record RetrievalSearchReqVO(@NotNull @Positive Long knowledgeId, @NotNull String query,
                                   @Min(1) @Max(100) Integer topK) {
    /** No Jackson scalar coercion or arbitrary extra search configuration. */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static RetrievalSearchReqVO parse(JsonNode node) {
        if (node == null || !node.isObject()) throw invalid();
        for (String key : node.propertyNames()) if (!Set.of("knowledgeId", "query", "topK").contains(key)) throw invalid();
        var id = node.path("knowledgeId"); var query = node.path("query"); var top = node.path("topK");
        if (!id.isIntegralNumber() || !id.canConvertToLong() || id.asLong() <= 0 || !query.isTextual()) throw invalid();
        Integer limit = null;
        if (!top.isMissingNode() && !top.isNull()) {
            if (!top.isIntegralNumber() || !top.canConvertToLong() || top.asLong() < 1 || top.asLong() > 100) throw invalid();
            limit = (int) top.asLong();
        }
        return new RetrievalSearchReqVO(id.asLong(), query.asString(), limit);
    }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid retrieval request"); }
}
