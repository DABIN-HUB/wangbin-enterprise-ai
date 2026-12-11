package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public record AiKnowledgeDocumentParseReqVO(
        @NotEmpty @Size(max = 20) @JsonDeserialize(using = StrictIds.class) List<@NotNull @Positive Long> ids) {
    /** Reject scalar coercion and bound allocation before accepting the complete JSON array. */
    public static final class StrictIds extends ValueDeserializer<List<Long>> {
        @Override public List<Long> deserialize(JsonParser p, DeserializationContext ctx) {
            if (!p.hasToken(JsonToken.START_ARRAY)) return ctx.reportInputMismatch(List.class,"ids must be an array of positive integers");
            List<Long> result = new ArrayList<>();
            var unique = new HashSet<Long>();
            while (p.nextToken() != JsonToken.END_ARRAY) {
                if (result.size() >= 20 || !p.hasToken(JsonToken.VALUE_NUMBER_INT))
                    return ctx.reportInputMismatch(List.class,"ids must contain at most 20 positive integers");
                long id = p.getLongValue();
                if (id <= 0 || !unique.add(id)) return ctx.reportInputMismatch(List.class,"ids must be positive and unique");
                result.add(id);
            }
            if (result.isEmpty()) return ctx.reportInputMismatch(List.class,"ids must not be empty");
            return List.copyOf(result);
        }
    }
}
