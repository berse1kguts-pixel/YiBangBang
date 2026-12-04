package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 裁剪报工提交参数
 *
 * <p>扫码报工传 token；电脑端报工传 bedId（可附带 cutPlanId 校验）。
 */
@Data
public class CutReportSubmitReq {

    /** 床次工票二维码令牌 */
    private String token;

    private Long bedId;

    private Long cutPlanId;

    private String remark;

    @Valid
    @NotEmpty(message = "请填写报工数量")
    private List<CutReportSizeReq> sizes;
}
