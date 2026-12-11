package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.tool;
import java.time.LocalDateTime;
public record AiToolRespVO(Long id, String code, String name, String definitionDescription, String description,
        Integer status, String requiredPermission, Integer timeoutMs, int maxTimeoutMs, Long revision,
        boolean canUpdate, boolean canGrant, LocalDateTime createTime, LocalDateTime updateTime) {}
