package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.tool;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
@Data
@EqualsAndHashCode(callSuper = true)
public class AiToolPageReqVO extends PageParam {
    @Size(max = 64) private String name;
    @Min(0) @Max(1) private Integer status;
}
