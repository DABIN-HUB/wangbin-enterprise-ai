package cn.iocoder.yudao.module.enterpriseai.service.session;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Only employee-visible text/tool parts. No arbitrary input/output or reasoning fields. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiSessionMessagePart(String partId, String partType, String text,
                                   String name, String title, String status, String summary) {
    public AiSessionMessagePart {
        if (partId == null || partId.isBlank() || partId.length() > 64) throw new IllegalArgumentException("Invalid part ID");
        if ("text".equals(partType)) {
            if (text == null || name != null || title != null || status != null || summary != null)
                throw new IllegalArgumentException("Invalid text part");
        } else if ("tool".equals(partType)) {
            if (text != null || name == null || name.isBlank() || title == null || status == null)
                throw new IllegalArgumentException("Invalid tool part");
        } else throw new IllegalArgumentException("Invalid part type");
    }

    public static AiSessionMessagePart text(String partId, String text) {
        return new AiSessionMessagePart(partId, "text", text, null, null, null, null);
    }
}
