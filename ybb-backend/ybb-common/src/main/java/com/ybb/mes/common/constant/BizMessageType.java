package com.ybb.mes.common.constant;

/**
 * 业务流转消息类型常量
 */
public final class BizMessageType {

    /** 班组排产任务分配 */
    public static final String TEAM_PLAN = "TEAM_PLAN";

    /** BOM物料清单/版本变更 */
    public static final String BOM_CHANGE = "BOM_CHANGE";

    /** 款式主档/规格/状态变更 */
    public static final String PRODUCT_CHANGE = "PRODUCT_CHANGE";

    /** 打样研发设计流转 */
    public static final String DEV_DESIGN = "DEV_DESIGN";

    /** 质量巡检/质检不合格预警 */
    public static final String QC_RECORD = "QC_RECORD";

    /** 金蝶数据同步事件 */
    public static final String KINGDEE_SYNC = "KINGDEE_SYNC";

    private BizMessageType() {
    }
}
