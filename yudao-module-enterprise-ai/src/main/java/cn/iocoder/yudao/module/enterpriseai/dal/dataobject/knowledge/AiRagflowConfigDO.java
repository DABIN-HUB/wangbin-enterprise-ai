package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiProviderEncryptTypeHandler;

@TableName(value = "eai_ragflow_config", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiRagflowConfigDO extends TenantBaseDO {
    @TableId
    private Long id;
    private String name;
    private String baseUrl;
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    @TableField(typeHandler = AiProviderEncryptTypeHandler.class, select = false, updateStrategy = FieldStrategy.NOT_NULL)
    private String encryptedApiKey;
    @TableField(exist = false) private Boolean hasKey;
    private String apiVersion;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) private String workspaceLabel;
    @JsonIgnore @ToString.Exclude private String remoteOwnerId;
    private Integer connectTimeoutMs;
    private Integer readTimeoutMs;
    private Integer status;
    private Long revision;
}
