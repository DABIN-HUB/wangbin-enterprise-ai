package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiProviderEncryptTypeHandler;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import java.util.Map;

@TableName(value = "eai_model_provider", autoResultMap = true)
@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelProviderDO extends TenantBaseDO {
    @TableId private Long id;
    private String name;
    private String avatar;
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    @TableField(typeHandler = AiProviderEncryptTypeHandler.class, select = false, updateStrategy = FieldStrategy.NOT_NULL)
    private String apiKey;
    private String platform;
    private String url;
    private Integer status;
    @TableField(typeHandler = Jackson3TypeHandler.class, updateStrategy = FieldStrategy.ALWAYS)
    private Map<String, String> headers;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
    private Long revision;
}
