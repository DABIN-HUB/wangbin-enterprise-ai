package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Set;

@Schema(description = "管理后台 - 可授权资源响应")
public record AiGrantableResourceRespVO(Long id, String name, Integer status, Long ownerDeptId,
                                        String ownerDeptName, Set<String> grantableActions, boolean canSave) { }
