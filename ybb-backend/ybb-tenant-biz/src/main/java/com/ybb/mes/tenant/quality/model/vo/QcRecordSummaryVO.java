package com.ybb.mes.tenant.quality.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 质检台账概览统计（全部按筛选时间范围统计，不再限定"今日"）
 */
@Data
public class QcRecordSummaryVO {

    /** 检验批次（时间范围内记录数） */
    private long inspectBatchCount;

    /** 检验总数（时间范围内抽检件数合计） */
    private long totalSampleQty;

    /** 合格率（%） */
    private BigDecimal qualifiedRate;

    /** 不良品总数 */
    private long totalDefectQty;

    /** 存在不良件的单据数（点击"不良品总数"下钻后的条数） */
    private long defectBatchCount;

    /** 待返工/待处置的不良单据数 */
    private long pendingReworkCount;

    /** AI 质检待出结果（排队中 + 识别中）的记录数 */
    private long aiPendingCount;

    /** 最易出事阶段（不良数最多的检验阶段） */
    private StageRisk worstStage;

    /** 最易出的问题（缺陷项 Top1） */
    private DefectTop topDefect;

    /** 缺陷 Top5（兼容保留） */
    private List<DefectTop> topDefects;

    @Data
    @AllArgsConstructor
    public static class StageRisk {
        /** 阶段编码 FABRIC/SEWING/PACK/OUTSOURCE */
        private String stage;
        /** 不良件数 */
        private long defectQty;
        /** 该阶段不良率（%） */
        private BigDecimal defectRate;
    }

    @Data
    @AllArgsConstructor
    public static class DefectTop {
        private String itemName;
        private long defectQty;
    }
}
