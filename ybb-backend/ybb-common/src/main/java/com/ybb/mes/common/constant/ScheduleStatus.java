package com.ybb.mes.common.constant;

/**
 * 生产排产单状态。
 */
public final class ScheduleStatus {

    /** 草稿 */
    public static final String DRAFT = "DRAFT";
    /** 已审核 */
    public static final String AUDITED = "AUDITED";
    /** 生产中 */
    public static final String IN_PROD = "IN_PROD";
    /** 已暂停（生产中临时停止，可恢复开工） */
    public static final String PAUSED = "PAUSED";
    /** 已完工 */
    public static final String FINISHED = "FINISHED";
    /** 已关闭 */
    public static final String CLOSED = "CLOSED";

    private ScheduleStatus() {
    }
}
