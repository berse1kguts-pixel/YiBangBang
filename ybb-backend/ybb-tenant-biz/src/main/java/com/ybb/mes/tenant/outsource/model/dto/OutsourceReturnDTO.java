package com.ybb.mes.tenant.outsource.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 委外回收登记请求：按委外回收单回收，勾选本次回厂的扎（整扎回收）。
 */
@Data
public class OutsourceReturnDTO {

    /** 委外单头ID */
    @NotNull(message = "请选择委外单")
    private Long orderId;

    /** 本次回收的委外单明细ID（至少一扎） */
    @NotEmpty(message = "请选择本次回收的扎")
    private List<Long> dispatchIds;

    /** 回收时间，留空取当前时间 */
    private LocalDateTime returnTime;

    private String remark;
}
