package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@TableName("eai_session")
@Data
@EqualsAndHashCode(callSuper = true)
public class AiSessionDO extends TenantBaseDO {
    @TableId private Long id;
    private Long agentId;
    private Long userId;
    private String title;
    private Long modelId;
    private Boolean pinned;
    private LocalDateTime pinnedTime;
    private Long revision;
}
