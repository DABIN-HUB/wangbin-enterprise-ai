package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import lombok.*;
import java.util.List;

@TableName(value = "eai_model", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelDO extends TenantBaseDO {
    @TableId private Long id;
    private Long providerId;
    private String name;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String description;
    private String iconUrl;
    private String model;
    private String platform;
    private Integer type;
    private Integer sort;
    private Integer status;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Double temperature;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer maxTokens;
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> inputModalities;
    private Long revision;
    private Boolean supportsStreaming;
    private Boolean supportsTools;
    private Boolean isDefault;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer contextTokenLimit;
}
