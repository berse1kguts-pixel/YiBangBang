package com.ybb.mes.tenant.basicdata.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 款式工艺路线工序明细整表保存参数
 */
@Data
@Schema(description = "工艺路线工序明细整表保存参数")
public class RoutingStepsSaveDTO {

    @Schema(description = "工艺路线ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long routingId;

    @Schema(description = "工序明细列表")
    private List<StepItemDTO> steps;

    @Data
    @Schema(description = "单道工序明细")
    public static class StepItemDTO {
        @Schema(description = "引用工序字典ID")
        private Long processId;

        @Schema(description = "所属工艺大类ID")
        private Long categoryId;

        @Schema(description = "所属工艺大类名称快照")
        private String categoryName;

        @Schema(description = "工序序号")
        private Integer stepSeq;

        @Schema(description = "工序编码")
        private String stepCode;

        @Schema(description = "工序名称")
        private String stepName;

        @Schema(description = "标准工时(秒)")
        private BigDecimal stdManHour;

        @Schema(description = "计件工价(元/件)")
        private BigDecimal piecePrice;

        @Schema(description = "是否质控点 1-是 0-否")
        private Integer isQcPoint;

        @Schema(description = "关联质检项编码列表(逗号分隔)")
        private String qcItemCodes;

        @Schema(description = "关联质检方案ID(md_qc_plan.id)")
        private Long qcPlanId;

        @Schema(description = "关联质检方案名称快照")
        private String qcPlanName;

        @Schema(description = "工序备注")
        private String remark;

        @Schema(description = "并行分支组标识 (相同非空字符串的 steps 属于同一并行组，null 表示顺序节点)")
        private String parallelGroup;

        @Schema(description = "工序投料物料配置JSON")
        private String materialJson;
    }
}
