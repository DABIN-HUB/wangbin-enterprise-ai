package cn.iocoder.yudao.module.enterpriseai.controller.admin.model.vo.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AiModelSetDefaultReqVO {
    @NotNull @Positive private Long id;
}
