package com.ybb.mes.common.constant;

/**
 * 交付风险标签（返回给前端展示）。
 */
public final class RiskTag {

    /** 正常 */
    public static final String NORMAL = "NORMAL";
    /** 已逾期 */
    public static final String OVERDUE = "OVERDUE";
    /** 紧急（2 天内到期） */
    public static final String URGENT = "URGENT";
    /** 关注（7 天内到期） */
    public static final String WATCH = "WATCH";

    private RiskTag() {
    }
}
