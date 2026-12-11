package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.*;
import java.net.URI;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

@Component
@ConfigurationProperties(prefix = "enterprise-ai.ragflow")
public class RagflowSettings {
    public static final String MASK = "******";
    private List<String> allowedBaseUrls = List.of();
    public List<String> getAllowedBaseUrls() { return allowedBaseUrls; }
    public void setAllowedBaseUrls(List<String> urls) { allowedBaseUrls = List.copyOf(urls); }

    public static String normalizeUrl(String value) {
        try {
            if (value == null || value.length() > 512 || !value.equals(value.strip())) throw new IllegalArgumentException();
            URI uri = URI.create(value);
            String scheme = uri.getScheme(), host = uri.getHost(), path = uri.getRawPath();
            if (scheme == null || host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getPort() == 0 || uri.getPort() > 65535
                    || (!scheme.equalsIgnoreCase("https") && !scheme.equalsIgnoreCase("http"))
                    || path == null || !path.matches("(?:/[A-Za-z0-9._~-]+)*/?")
                    || !uri.normalize().getRawPath().equals(path)) throw new IllegalArgumentException();
            path = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
            if (path.toLowerCase(Locale.ROOT).endsWith("/api/v1")) throw new IllegalArgumentException();
            scheme = scheme.toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            if ((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80)) port = -1;
            return scheme + "://" + host.toLowerCase(Locale.ROOT) + (port == -1 ? "" : ":" + port) + path;
        } catch (IllegalArgumentException ex) { throw exception(RAGFLOW_CONFIG_INVALID); }
    }
    public String requireAllowedUrl(String value) {
        String url = normalizeUrl(value);
        if (allowedBaseUrls.stream().noneMatch(allowed -> normalizeUrl(allowed).equals(url))) throw exception(CONFIG_NOT_EXISTS);
        return url;
    }
    public static void validateKey(String key) {
        if (key == null || MASK.equals(key) || !key.matches("[!-~]{1,2048}")) throw exception(RAGFLOW_CONFIG_INVALID);
    }
    public static void validateTimeouts(Integer connect, Integer read) {
        if (connect == null || read == null || connect < RagflowApiVersion.CONNECT_MIN || connect > RagflowApiVersion.CONNECT_MAX
                || read < RagflowApiVersion.READ_MIN || read > RagflowApiVersion.READ_MAX) throw exception(RAGFLOW_CONFIG_INVALID);
    }
}
