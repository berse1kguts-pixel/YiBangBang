package com.ybb.mes.common.constant;

/**
 * 生产任务单受理状态。
 */
public final class MoTaskAcceptStatus {

    /** 待受理 */
    public static final String PENDING = "PENDING";
    /** 已受理 */
    public static final String ACCEPTED = "ACCEPTED";
    /** 已驳回 */
    public static final String REJECTED = "REJECTED";
    /** 已关闭 */
    public static final String CLOSED = "CLOSED";

    private MoTaskAcceptStatus() {
    }
}
