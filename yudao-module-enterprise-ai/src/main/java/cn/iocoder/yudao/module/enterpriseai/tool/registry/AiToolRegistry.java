package cn.iocoder.yudao.module.enterpriseai.tool.registry;

import org.springframework.stereotype.Component;
import java.util.*;

/** Immutable code-owned catalog. No configuration source can create a definition. */
@Component("enterpriseAiToolRegistry")
public final class AiToolRegistry {
    public static final String KNOWLEDGE_SEARCH = "knowledge_search";
    public static final int MIN_TIMEOUT_MS = 100, MAX_TIMEOUT_MS = 60_000;
    private final Map<String, Definition> definitions;

    public record Definition(String code, String description, String inputSchema, String requiredPermission,
                             int defaultTimeoutMs, int maxTimeoutMs, AiRegisteredTool implementation) {
        public boolean validTimeout(Integer timeout) {
            return timeout != null && timeout >= MIN_TIMEOUT_MS && timeout <= maxTimeoutMs;
        }
    }

    public AiToolRegistry(List<AiRegisteredTool> tools) {
        Map<String, Definition> entries = new TreeMap<>();
        for (AiRegisteredTool tool : tools) {
            String code = tool.code(), description = tool.description(), schema = tool.inputSchema(), permission = tool.requiredPermission();
            int timeout = tool.defaultTimeoutMs(), max = tool.maxTimeoutMs();
            if (code == null || !code.matches("[a-z][a-z0-9_]{0,63}") || KNOWLEDGE_SEARCH.equals(code)
                    || description == null || description.isBlank() || description.length() > 500
                    || permission == null || permission.length() > 128 || !permission.matches("[a-zA-Z0-9_-]+(:[a-zA-Z0-9_-]+)+")
                    || timeout < MIN_TIMEOUT_MS || max > MAX_TIMEOUT_MS || timeout > max) {
                throw new IllegalArgumentException("Invalid registered enterprise read-only tool definition");
            }
            AiToolArguments.validateSchema(schema);
            if (entries.putIfAbsent(code, new Definition(code, description, schema, permission, timeout, max, tool)) != null) {
                throw new IllegalArgumentException("Duplicate registered enterprise tool code");
            }
        }
        definitions = Collections.unmodifiableMap(entries);
    }
    public Set<String> codes() { return definitions.keySet(); }
    public Collection<Definition> definitions() { return definitions.values(); }
    public Definition find(String code) { return code == null ? null : definitions.get(code); }
}
