package cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/** One retained evaluation per tenant, message attempt and employee. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("eai_session_message_feedback")
public class AiSessionMessageFeedbackDO extends TenantBaseDO {
    @TableId private Long id;
    private Long messageId;
    private Long userId;
    private String feedbackType;
    @ToString.Exclude private String comment;
    private Integer status;
}
