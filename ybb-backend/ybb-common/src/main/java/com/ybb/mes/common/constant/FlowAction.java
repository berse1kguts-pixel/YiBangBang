package com.ybb.mes.common.constant;

/**
 * 扎包流转动作。
 */
public final class FlowAction {

    /** 发扎 */
    public static final String ISSUE = "ISSUE";
    /** 工序报工 */
    public static final String REPORT = "REPORT";
    /** 质检 */
    public static final String QC = "QC";
    /** 作废 */
    public static final String VOID = "VOID";
    /** 发外协 */
    public static final String OUTSOURCE_SEND = "OUTSOURCE_SEND";
    /** 外协回厂 */
    public static final String OUTSOURCE_RETURN = "OUTSOURCE_RETURN";
    /** 外协回厂质检判定 */
    public static final String OUTSOURCE_INSPECT = "OUTSOURCE_INSPECT";
    /** 返工再发出 */
    public static final String OUTSOURCE_RESEND = "OUTSOURCE_RESEND";
    /** 取消外协 */
    public static final String OUTSOURCE_CANCEL = "OUTSOURCE_CANCEL";
    /** 结束委外（返工不再外协，转内部处理） */
    public static final String OUTSOURCE_CLOSE = "OUTSOURCE_CLOSE";

    private FlowAction() {
    }
}
