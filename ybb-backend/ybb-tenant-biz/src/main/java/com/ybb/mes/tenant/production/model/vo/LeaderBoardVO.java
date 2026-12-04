package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 组长工段任务完成情况（移动端）：界面统一，数据按所属工段/班组过滤
 */
@Data
public class LeaderBoardVO {

    /** 工段/班组名 */
    private String teamName;

    /** 下发任务扎数 */
    private Long issuedCount;

    /** 已完成扎数 */
    private Long finishedCount;

    /** 完成率 % */
    private Integer completionRate;

    /** 在制件数 */
    private BigDecimal inProductionQty;

    /** 任务明细 */
    private List<TaskItem> taskList;

    @Data
    public static class TaskItem {
        /** 扎号 */
        private String bundleNo;
        /** 裁剪计划号 */
        private String cutPlanNo;
        /** 商品 */
        private String productName;
        /** 当前工序（未开工显示待开工） */
        private String stepName;
        /** 扎件数 */
        private BigDecimal qty;
        /** 已报工序数 */
        private Integer doneSteps;
        /** 工艺总工序数 */
        private Integer totalSteps;
        /** 状态：WAIT_ISSUE 待发 / ISSUED 已发 / IN_PROGRESS 在制 / FINISHED 已完成 */
        private String status;
    }
}
