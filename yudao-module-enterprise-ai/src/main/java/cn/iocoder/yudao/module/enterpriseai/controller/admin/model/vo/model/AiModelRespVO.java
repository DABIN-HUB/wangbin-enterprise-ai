package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model;

import java.time.LocalDateTime;
import java.util.List;

public record AiModelRespVO(Long id, String name, Long providerId, String providerName,
                            String model, String platform, Integer type, Integer status,
                            Boolean supportsStreaming, Boolean supportsTools, List<String> inputModalities,
                            Integer contextTokenLimit, Integer maxTokens, Boolean isDefault,
                            String description, Double temperature, Integer sort,
                            Integer providerStatus, LocalDateTime createTime) {
}
