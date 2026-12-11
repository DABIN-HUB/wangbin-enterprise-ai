package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 资源授权响应")
public record AiResourceGrantRespVO(Long id, String subjectType, Long subjectId, String subjectName,
                                    Boolean includeChildren, String action, LocalDateTime expireTime,
                                    Integer status, Long grantorId, boolean expired, boolean canModify) { }
