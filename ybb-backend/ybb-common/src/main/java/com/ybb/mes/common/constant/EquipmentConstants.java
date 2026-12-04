package com.ybb.mes.common.constant;

/**
 * 设备与点检相关固定码值。
 */
public final class EquipmentConstants {

    /** 设备状态：正常 */
    public static final String STATUS_NORMAL = "NORMAL";
    /** 设备状态：报废 */
    public static final String STATUS_SCRAP = "SCRAP";
    /** 默认设备类型 */
    public static final String DEFAULT_TYPE = "OTHER";

    /** 点检类型：日检 */
    public static final String INSPECT_DAILY = "DAILY";
    /** 点检类型：周检 */
    public static final String INSPECT_WEEKLY = "WEEKLY";
    /** 点检类型：月检 */
    public static final String INSPECT_MONTHLY = "MONTHLY";
    /** 点检类型：专项检 */
    public static final String INSPECT_SPECIAL = "SPECIAL";

    /** 点检结果：正常 */
    public static final String RESULT_NORMAL = "NORMAL";
    /** 点检结果：异常 */
    public static final String RESULT_ABNORMAL = "ABNORMAL";
    /** 异常处理：待处理 */
    public static final String HANDLE_PENDING = "PENDING";
    /** 异常处理：已处理 */
    public static final String HANDLE_DONE = "DONE";

    private EquipmentConstants() {
    }
}
