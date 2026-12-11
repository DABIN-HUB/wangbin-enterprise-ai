package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model;

import java.util.List;

public record AiModelSimpleRespVO(Long id, String name, Long providerId, String providerName,
                                  String model, String platform, Integer type, Integer status,
                                  Boolean supportsStreaming, Boolean supportsTools, List<String> inputModalities,
                                  Integer contextTokenLimit, Integer maxTokens, Boolean isDefault) {
}
