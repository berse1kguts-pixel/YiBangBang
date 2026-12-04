package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 裁剪床次保存参数
 */
@Data
public class CutPlanBedSaveReq {

    @NotBlank(message = "请填写床号")
    private String bedNo;

    @NotNull(message = "请填写拉布层数")
    @Min(value = 1, message = "拉布层数必须大于 0")
    private Integer layerCount;

    @Valid
    private List<CutPlanSizeSaveReq> sizes;
}
