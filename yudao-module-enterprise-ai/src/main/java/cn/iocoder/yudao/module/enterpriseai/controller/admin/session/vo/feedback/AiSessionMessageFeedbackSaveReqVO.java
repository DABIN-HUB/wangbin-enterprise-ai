package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.feedback;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.util.Set;

public record AiSessionMessageFeedbackSaveReqVO(@NotNull @Positive Long messageId,
                                                @NotNull @Pattern(regexp = "LIKE|DISLIKE") String feedbackType,
                                                @Size(max = 1000) String comment) {
    /** Accept positive local Long IDs without JS precision loss, and reject scalar coercion or extra fields. */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AiSessionMessageFeedbackSaveReqVO parse(JsonNode node) {
        if (node == null || !node.isObject()) throw invalid();
        for (String key : node.propertyNames()) if (!Set.of("messageId", "feedbackType", "comment").contains(key)) throw invalid();
        var id = node.path("messageId");
        var type = node.path("feedbackType");
        var comment = node.path("comment");
        long messageId;
        if (id.isIntegralNumber() && id.canConvertToLong()) messageId = id.asLong();
        else if (id.isTextual() && id.asString().matches("[0-9]{1,19}")) {
            try { messageId = Long.parseLong(id.asString()); }
            catch (NumberFormatException ex) { throw invalid(); }
        } else throw invalid();
        if (messageId <= 0 || !type.isTextual() || !("LIKE".equals(type.asString()) || "DISLIKE".equals(type.asString()))
                || !comment.isMissingNode() && !comment.isNull() && !comment.isTextual()) throw invalid();
        return new AiSessionMessageFeedbackSaveReqVO(messageId, type.asString(), comment.isTextual() ? comment.asString() : null);
    }

    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid feedback request"); }

    @Override public String toString() { return "AiSessionMessageFeedbackSaveReqVO[messageId=" + messageId + "]"; }
}
