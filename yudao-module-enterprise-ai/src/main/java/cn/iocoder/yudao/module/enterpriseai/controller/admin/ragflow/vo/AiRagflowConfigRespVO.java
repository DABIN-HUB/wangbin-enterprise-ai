package cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo;
import java.time.LocalDateTime;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
public record AiRagflowConfigRespVO(Long id, boolean configured, String name, String baseUrl, String apiVersion,
        String workspaceLabel, int connectTimeoutMs, int readTimeoutMs, int status, Long revision,
        boolean hasKey, String maskedKey, boolean connectionLocked, boolean canReplaceKey, boolean canClearKey,
        LocalDateTime updateTime) {}
