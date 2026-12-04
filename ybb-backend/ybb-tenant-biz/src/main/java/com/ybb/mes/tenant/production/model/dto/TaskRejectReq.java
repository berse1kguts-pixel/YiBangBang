package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 拒绝生产任务单
 */
@Data
public class TaskRejectReq {

    @NotBlank(message = "请填写拒绝原因")
    private String reason;
}
