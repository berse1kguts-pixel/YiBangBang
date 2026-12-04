package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 金蝶生产任务单实时详情（点击「查看商品明细」时实时查询，不落本地快照）
 */
@Data
public class KingdeeTaskDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String billNo;

    /** 领料状态 */
    private String pickStatus;

    /** 入库状态 */
    private String realIoStatus;

    private String deptName;

    private String plannerName;

    private String remark;

    private LocalDateTime queryTime;

    private List<Product> products;

    /** 商品分录（金蝶 material_entity） */
    @Data
    public static class Product implements Serializable {

        private static final long serialVersionUID = 1L;

        private String entryId;

        /** 商品编码 */
        private String productNumber;

        /** 商品名称 */
        private String productName;

        /** 规格型号 */
        private String model;

        /** 颜色（金蝶辅助属性1） */
        private String colorText;

        /** 尺码（金蝶辅助属性2） */
        private String sizeText;

        /** 单位 */
        private String unitName;

        /** 数量 */
        private BigDecimal qty;

        /** 仓库 */
        private String stockName;

        /** 可用库存 */
        private BigDecimal invQty;

        /** 客户 */
        private String customerName;

        /** BOM编号 */
        private String bomNumber;

        /** 计划开工日期 */
        private String planCommitDate;

        /** 计划完工日期 */
        private String planFinishDate;

        /** 已执行入库数量 */
        private BigDecimal inQty;

        /** 商品备注 */
        private String remark;

        /** 本地已排数量 */
        private BigDecimal scheduledQty;

        /** 本地可排数量 */
        private BigDecimal remainingQty;

        private List<Material> materials;
    }

    /** 材料分录（金蝶 sub_material_entity） */
    @Data
    public static class Material implements Serializable {

        private static final long serialVersionUID = 1L;

        private String entryId;

        /** 物料金蝶内码ID（用于匹配实时库存） */
        private String materialId;

        /** 物料编码 */
        private String materialNumber;

        /** 物料名称 */
        private String materialName;

        /** 规格型号 */
        private String model;

        /** 所属商品的 BOM编号 */
        private String bomNumber;

        /** 仓库 */
        private String stockName;

        /** 来源（仓位/工位） */
        private String source;

        /** 即时库存（实时金蝶库存） */
        private BigDecimal instantQty;

        /** 可用库存（实时金蝶库存） */
        private BigDecimal validQty;

        /** 单位 */
        private String unitName;

        /** 材料用量（分子） */
        private BigDecimal numerator;

        /** 产品产量（分母） */
        private BigDecimal denominator;

        /** 损耗率(%) */
        private BigDecimal lossRate;

        /** 标准用量 */
        private BigDecimal stdQty;

        /** 损耗数量 */
        private BigDecimal lossQty;

        /** 计划投料数 */
        private BigDecimal planQty;

        /** 应领数量 */
        private BigDecimal mustQty;

        /** 发料方式：D-直接领料 A-倒冲领料 B-不发料 */
        private String issuePattern;

        /** 已领数量 */
        private BigDecimal realOutQty;

        /** 已执行领料数量 */
        private BigDecimal outQty;

        /** 物料备注 */
        private String remark;
    }
}
