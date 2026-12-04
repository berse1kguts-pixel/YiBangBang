package com.ybb.mes.tenant.quality.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 质检方案保存请求（含检测项明细）
 */
@Data
public class QcPlanSaveDTO {

    /** 方案编码，不传则由 CAS 发号服务自动颁发 */
    private String planCode;

    @NotBlank(message = "方案名称不能为空")
    private String planName;

    /** CATEGORY / STYLE / PROCESS */
    private String planType;

    private Long targetId;

    private String targetName;

    /** FABRIC / SEWING / PACK / OUTSOURCE（环节） */
    private String inspectStage;

    /** 检验类型（时机）：FIRST_ARTICLE / PATROL / FINAL / INCOMING */
    private String inspectType;

    /** FULL / PERCENT / AQL / FIXED_QTY */
    private String sampleType;

    private BigDecimal sampleRate;

    private Integer fixedSampleQty;

    private String aqlStandard;

    private Integer status;

    private String remark;

    @Valid
    private List<QcPlanItemDTO> items;

    @Data
    public static class QcPlanItemDTO {

        private Long qcItemId;

        @NotBlank(message = "质检项编码不能为空")
        private String itemCode;

        @NotBlank(message = "质检项名称不能为空")
        private String itemName;

        /** CRITICAL / MAJOR / MINOR */
        private String grade;

        /** VISUAL / MEASURE / TOUCH / TEST */
        private String inspectMethod;

        private String standardDesc;

        private Integer allowDefectQty;

        private Integer sortOrder;
    }
}
