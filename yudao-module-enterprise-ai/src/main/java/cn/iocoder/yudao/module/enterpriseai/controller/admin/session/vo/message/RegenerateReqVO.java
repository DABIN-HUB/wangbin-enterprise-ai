package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

import jakarta.validation.constraints.*;

/** Retry the exact persisted question; no caller-supplied text or retrieval selection. */
public record RegenerateReqVO(@NotNull @Positive Long sessionId,
                              @NotNull @Positive Long messageId,
                              @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String clientRequestId) {}
