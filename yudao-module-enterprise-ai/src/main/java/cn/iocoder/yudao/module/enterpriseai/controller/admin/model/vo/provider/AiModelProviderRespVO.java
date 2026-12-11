package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.provider;

import java.time.LocalDateTime;
import java.util.Map;

public record AiModelProviderRespVO(Long id, String name, String platform, String url, String remark,
                                     Integer status, boolean hasKey, String maskedKey, Map<String, String> headers,
                                     Long revision, LocalDateTime createTime) {
}
