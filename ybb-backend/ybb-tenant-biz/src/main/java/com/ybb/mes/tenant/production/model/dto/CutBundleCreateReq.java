package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 新建裁片分包参数
 */
@Data
public class CutBundleCreateReq {

    @NotNull(message = "请选择裁剪计划")
    private Long cutPlanId;

    @NotNull(message = "请选择床次")
    private Long bedId;

    private String remark;

    @Valid
    @NotEmpty(message = "请填写分包明细")
    private List<CutBundleItemReq> bundles;
}
