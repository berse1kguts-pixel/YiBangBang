package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 排产单工段/工序完工进度
 */
@Data
public class ScheduleSectionProgressVO {

    private Long scheduleId;

    private String scheduleNo;

    /** 按排产明细行（商品）分组 */
    private List<ProductSection> products;

    @Data
    public static class ProductSection {
        private Long scheduleItemId;
        private String productNumber;
        private String productName;
        /** 排产计划数量 */
        private BigDecimal scheduleQty;
        /** 本商品扎包件数合计（工序完成分母） */
        private BigDecimal bundleQty;
        /** 成品件数（FINISHED 扎包 qty 之和，与列表成品进度一致） */
        private BigDecimal finishedQty;
        /** 成品进度百分比 */
        private BigDecimal finishedPercent;
        private Integer sectionTotal;
        private Integer sectionDone;
        private BigDecimal sectionPercent;
        private List<Section> sections;
    }

    @Data
    public static class Section {
        /** CUT/SEW/PACK/OTHER */
        private String sectionCode;
        private String sectionName;
        /** CUT_PLAN-裁剪按计划/床次报工，BUNDLE-按扎单报工 */
        private String source;
        private Integer stepTotal;
        private Integer stepDone;
        private Boolean done;
        /** 工段完成件数：各工序已报数量取最小值 */
        private BigDecimal finishedQty;
        /** 工段完成分母（扎包件数，裁剪无扎包时取计划数） */
        private BigDecimal sectionQty;
        private BigDecimal progressPercent;
        /** 仅裁剪工段有值 */
        private CutPlanProgress cutPlan;
        private List<Step> steps;
    }

    @Data
    public static class Step {
        private Long stepId;
        private Integer stepSeq;
        private String stepCode;
        private String stepName;
        private String parallelGroup;
        private BigDecimal shouldQty;
        private BigDecimal reportedQty;
        private BigDecimal progressPercent;
        private Boolean done;
        private String note;
    }

    @Data
    public static class CutPlanProgress {
        private BigDecimal planQty;
        private BigDecimal cutQty;
        private Boolean done;
    }
}
