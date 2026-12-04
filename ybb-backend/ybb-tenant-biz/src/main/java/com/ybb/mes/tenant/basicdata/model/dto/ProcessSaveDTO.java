package com.ybb.mes.tenant.basicdata.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 工序字典保存参数
 */
@Data
@Schema(description = "工序字典保存参数")
public class ProcessSaveDTO {

    @Schema(description = "工序ID (为空表示新增)")
    private Long id;

    @Schema(description = "所属大类ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long categoryId;

    @Schema(description = "工序编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String processCode;

    @Schema(description = "工序名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String processName;

    @Schema(description = "参考标准工时(秒)")
    private BigDecimal stdManHour;

    @Schema(description = "参考计件单价(元/件)")
    private BigDecimal piecePrice;

    @Schema(description = "关联质检项编码列表(逗号分隔)")
    private String qcItemCodes;

    @Schema(description = "排序序号")
    private Integer sortNo;

    @Schema(description = "状态 1-启用 0-停用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
