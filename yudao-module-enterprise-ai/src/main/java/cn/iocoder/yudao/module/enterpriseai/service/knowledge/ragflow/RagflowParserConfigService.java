package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowApiVersion;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClientException.Kind.INVALID_REQUEST;

/** Canonical v1.1.0 dataset component whitelist. Empty options express remote defaults, not a guaranteed reset. */
public final class RagflowParserConfigService {
    private RagflowParserConfigService() {}
    public static final String GENERAL_COMPONENT = "GeneralChunker:SixApplesFall";
    public static final int CHUNK_MIN = 1, CHUNK_MAX = 8192, DELIMITERS_MAX = 32, DELIMITER_LENGTH_MAX = 128;

    private static void require(boolean valid) {
        if (!valid) throw new RagflowClientException(INVALID_REQUEST, false);
    }

    public static boolean validEmbedding(String model) {
        return model != null && model.length() <= 255 && model.matches("[^@\\s]+@[^@\\s]+")
                && model.codePoints().noneMatch(c -> Character.isISOControl(c) || Character.isWhitespace(c) || Character.isSpaceChar(c));
    }

    public static Map<String, Object> validate(String parser, Map<String, Object> config) {
        require(parser != null && RagflowApiVersion.PARSERS.contains(parser));
        if (config == null || config.isEmpty()) return Map.of();
        require("general".equals(parser) && config.size() == 1 && config.get(GENERAL_COMPONENT) instanceof Map<?, ?>);
        Map<?, ?> component = (Map<?, ?>) config.get(GENERAL_COMPONENT);
        Map<String, Object> validated = new LinkedHashMap<>();
        component.forEach((key, value) -> {
            require(key instanceof String && value != null);
            String field = (String) key;
            switch (field) {
                case "chunk_token_size" -> {
                    require(value instanceof Integer n && n >= CHUNK_MIN && n <= CHUNK_MAX);
                    validated.put(field, value);
                }
                case "delimiters" -> {
                    require(value instanceof List<?> l && l.size() <= DELIMITERS_MAX && l.stream().allMatch(
                            x -> x instanceof String s && !s.isEmpty() && s.length() <= DELIMITER_LENGTH_MAX));
                    validated.put(field, List.copyOf((List<?>) value));
                }
                case "parent_child" -> validated.put(field, parentChild(value));
                default -> require(false);
            }
        });
        return Map.of(GENERAL_COMPONENT, Map.copyOf(validated));
    }

    private static Map<String, Object> parentChild(Object value) {
        require(value instanceof Map<?, ?>);
        Map<?, ?> fields = (Map<?, ?>) value;
        require(fields.keySet().stream().allMatch(k -> "use_parent_child".equals(k) || "children_delimiter".equals(k))
                && fields.get("use_parent_child") instanceof Boolean);
        boolean enabled = (Boolean) fields.get("use_parent_child");
        Object delimiter = fields.get("children_delimiter");
        require(!fields.containsKey("children_delimiter") || delimiter instanceof String s && s.length() <= DELIMITER_LENGTH_MAX);
        require(!enabled || delimiter instanceof String s && !s.isEmpty());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("use_parent_child", enabled);
        if (delimiter != null) result.put("children_delimiter", delimiter);
        return Map.copyOf(result);
    }
}
