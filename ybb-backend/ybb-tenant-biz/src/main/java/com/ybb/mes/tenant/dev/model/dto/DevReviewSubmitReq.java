package com.ybb.mes.tenant.dev.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 提交审版结果入参
 */
@Data
public class DevReviewSubmitReq {

    private Long projectId;

    /** APPROVED / REJECTED */
    @NotBlank(message = "评审结果不能为空")
    private String reviewStatus;

    private String reviewRemark;
}
