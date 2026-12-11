package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

import jakarta.validation.constraints.*;
import java.util.List;

/** T24 consumes this request at its actual SSE endpoint; T21 has no send HTTP mapping. */
public record SendReqVO(@NotNull @Positive Long sessionId,
                        @NotBlank @Size(max = 16000) String content,
                        @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String clientRequestId,
                        @Size(max = 100) List<@NotNull @Positive Long> scopeKnowledgeIds) {}
