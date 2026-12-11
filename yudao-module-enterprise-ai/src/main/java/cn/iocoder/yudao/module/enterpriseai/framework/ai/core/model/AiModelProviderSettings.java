package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

@Component
@ConfigurationProperties(prefix = "enterprise-ai.model")
public class AiModelProviderSettings {
    public static final String PLATFORM = "OPENAI_COMPATIBLE";
    public static final String MASK = "******";
    private List<String> allowedBaseUrls = List.of();

    public List<String> getAllowedBaseUrls() { return allowedBaseUrls; }
    public void setAllowedBaseUrls(List<String> urls) { allowedBaseUrls = List.copyOf(urls); }

    public static String normalizeUrl(String value) {
        try {
            if (value == null || value.length() > 1024 || !value.equals(value.strip())) throw new IllegalArgumentException();
            URI uri = URI.create(value);
            String scheme = uri.getScheme(), host = uri.getHost(), path = uri.getRawPath();
            if (scheme == null || host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getPort() == 0 || uri.getPort() > 65535
                    || (!scheme.equalsIgnoreCase("https") && !scheme.equalsIgnoreCase("http"))
                    || path == null || !path.matches("(?:/[A-Za-z0-9._~-]+)*/?")
                    || !uri.normalize().getRawPath().equals(path)) throw new IllegalArgumentException();
            scheme = scheme.toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            if ((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80)) port = -1;
            return scheme + "://" + host.toLowerCase(Locale.ROOT) + (port == -1 ? "" : ":" + port)
                    + (path.endsWith("/") ? path.substring(0, path.length() - 1) : path);
        } catch (IllegalArgumentException ex) {
            throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        }
    }

    public String requireAllowedUrl(String value) {
        String url = normalizeUrl(value);
        if (allowedBaseUrls.stream().noneMatch(allowed -> normalizeUrl(allowed).equals(url))) {
            throw exception(CONFIG_NOT_EXISTS);
        }
        return url;
    }

    public static Map<String, String> validateHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) return Map.of();
        Map<String, String> result = new LinkedHashMap<>();
        for (var entry : headers.entrySet()) {
            String name = entry.getKey(), value = entry.getValue();
            String canonical = "OpenAI-Organization".equalsIgnoreCase(name) ? "OpenAI-Organization"
                    : "OpenAI-Project".equalsIgnoreCase(name) ? "OpenAI-Project" : null;
            if (canonical == null || value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,127}")
                    || result.putIfAbsent(canonical, value) != null) throw exception(MODEL_PROVIDER_CONFIG_INVALID);
        }
        return Map.copyOf(result);
    }

    public static boolean replacementKey(String key) {
        return key != null && !key.isBlank() && !MASK.equals(key);
    }

    public static void validateKey(String key) {
        if (!replacementKey(key) || !key.matches("[!-~]{1,2048}")) throw exception(MODEL_PROVIDER_CONFIG_INVALID);
    }
}
