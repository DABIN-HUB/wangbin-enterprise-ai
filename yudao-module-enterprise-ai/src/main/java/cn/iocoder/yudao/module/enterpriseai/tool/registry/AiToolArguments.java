package cn.iocoder.yudao.module.enterpriseai.tool.registry;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.util.*;

/** Closed, bounded schema subset for reviewed information queries. Only flat scalar parameters are supported.
 * Unknown schema keywords, nested objects, arrays and unlisted arguments are rejected, not ignored.
 */
public final class AiToolArguments {
    private static final int MAX_JSON = 8192, MAX_FIELDS = 32;
    private static final JsonMapper JSON = JsonMapper.builder(tools.jackson.core.json.JsonFactory.builder()
                    .streamReadConstraints(tools.jackson.core.StreamReadConstraints.builder().maxNestingDepth(4)
                            .maxDocumentLength(MAX_JSON).maxStringLength(2048).maxNameLength(64).maxNumberLength(64).build()).build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).build();
    private AiToolArguments() {}

    private static JsonNode parse(String value) {
        if (value == null || value.length() > MAX_JSON) throw invalid();
        JsonNode node = JSON.readTree(value);
        if (node == null || !node.isObject() || node.size() > MAX_FIELDS) throw invalid();
        return node;
    }

    public static void validateSchema(String schema) { checkedSchema(schema); }

    private static JsonNode checkedSchema(String schema) {
        JsonNode root = parse(schema);
        if (!"object".equals(root.path("type").asString()) || !root.path("additionalProperties").isBoolean()
                || root.path("additionalProperties").asBoolean() || !root.path("properties").isObject()
                || root.path("properties").size() > MAX_FIELDS || !root.path("required").isArray()
                || root.path("required").size() > MAX_FIELDS) throw invalid();
        for (String key : root.propertyNames()) if (!Set.of("type", "additionalProperties", "properties", "required").contains(key)) throw invalid();
        JsonNode props = root.path("properties");
        Set<String> required = new HashSet<>();
        for (JsonNode key : root.path("required")) if (!key.isTextual() || !props.has(key.asString()) || !required.add(key.asString())) throw invalid();
        for (String key : props.propertyNames()) {
            if (!key.matches("[a-zA-Z][a-zA-Z0-9_]{0,63}") || Set.of("tenantid", "userid", "agentid", "sessionid", "messageid", "tenant_id", "user_id", "agent_id", "session_id", "message_id").contains(key.toLowerCase(Locale.ROOT))) throw invalid();
            JsonNode field = props.path(key);
            if (!field.isObject() || !Set.of("string", "integer", "number", "boolean").contains(field.path("type").asString())) throw invalid();
            for (String attr : field.propertyNames()) if (!Set.of("type", "description").contains(attr)) throw invalid();
            if (field.has("description") && (!field.path("description").isTextual() || field.path("description").asString().length() > 500)) throw invalid();
        }
        return root;
    }

    public static Map<String, Object> parseArguments(String schema, String input) {
        JsonNode root = checkedSchema(schema), values = parse(input), props = root.path("properties");
        for (JsonNode key : root.path("required")) if (!values.has(key.asString())) throw invalid();
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : values.propertyNames()) {
            if (!props.has(key)) throw invalid();
            JsonNode value = values.path(key);
            Object scalar = switch (props.path(key).path("type").asString()) {
                case "string" -> value.isTextual() && value.asString().length() <= 2048 ? value.asString() : null;
                case "integer" -> value.isIntegralNumber() && value.canConvertToLong() ? value.asLong() : null;
                case "number" -> value.isNumber() && Double.isFinite(value.asDouble()) ? value.decimalValue() : null;
                case "boolean" -> value.isBoolean() ? value.asBoolean() : null;
                default -> null;
            };
            if (scalar == null || scalar instanceof BigDecimal d && (d.precision() > 32 || Math.abs((long) d.scale()) > 32)) throw invalid();
            result.put(key, scalar);
        }
        return Collections.unmodifiableMap(result);
    }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid enterprise tool schema or arguments"); }
}
