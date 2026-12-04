package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 裁剪计划保存参数
 */
@Data
public class CutPlanSaveReq {

    /** 关联排产单 */
    @NotNull(message = "请选择排产单")
    private Long scheduleId;

    /** 商品编码（同一排产单可能包含多个商品） */
    @NotBlank(message = "请选择商品")
    private String productNumber;

    @NotNull(message = "请选择计划裁剪日期")
    private LocalDate cutDate;

    /** 裁剪班组 */
    @NotNull(message = "请选择裁剪班组")
    private Long teamId;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少添加一个裁剪床次")
    private List<CutPlanBedSaveReq> beds;
}
