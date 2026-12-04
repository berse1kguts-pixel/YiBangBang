package com.ybb.mes.tenant.quality.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 质检记录提交请求（车间录入/扫码录入）
 */
@Data
public class QcRecordSubmitDTO {

    private Long planId;

    private Long taskId;

    private String taskNo;

    private String productStyleNo;

    private String productName;

    private String bedNo;

    private String bundleNo;

    private Long routingStepId;

    private String stepName;

    /**
     * 检验阶段。实际入库以质检方案的 inspect_stage 为准（FABRIC/SEWING/PACK/OUTSOURCE），
     * 此字段仅作兼容回退，前端不再手选。
     */
    private String inspectType;

    private Integer totalBatchQty;

    private Integer sampleQty;

    private String inspectorName;

    /** 不传则由后端按缺陷等级自动判定 */
    private String inspectResult;

    private String disposition;

    private String remark;

    @Valid
    private List<QcRecordDetailDTO> details;

    @Data
    public static class QcRecordDetailDTO {

        private Long qcItemId;

        private String itemCode;

        @NotBlank(message = "缺陷项名称不能为空")
        private String itemName;

        private String grade;

        private Integer defectQty;

        private String defectReason;

        private List<String> photoUrls;

        private String reworkStatus;
    }
}
