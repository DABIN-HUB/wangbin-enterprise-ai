package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Internal, short-lived configuration snapshot. Never serialize to a controller response. */
public record RagflowConnection(Long tenantId, Long configId, Long revision, String baseUrl, String apiVersion,
                                @JsonIgnore String apiKey, int connectTimeoutMs, int readTimeoutMs) {
    @Override public String toString() { return "RagflowConnection[redacted]"; }
}
