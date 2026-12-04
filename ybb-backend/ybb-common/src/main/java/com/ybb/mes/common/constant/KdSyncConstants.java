package com.ybb.mes.common.constant;

/**
 * 金蝶同步状态、模式与触发方式。
 */
public final class KdSyncConstants {

    /** 同步游标状态：空闲 */
    public static final String STATUS_IDLE = "IDLE";
    /** 同步游标状态：同步中 */
    public static final String STATUS_RUNNING = "RUNNING";
    /** 同步游标状态：成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";
    /** 同步游标状态：部分成功 */
    public static final String STATUS_PARTIAL = "PARTIAL";
    /** 同步游标状态：失败 */
    public static final String STATUS_FAILED = "FAILED";

    /** 同步模式：增量 */
    public static final String MODE_INCREMENTAL = "INCREMENTAL";
    /** 同步模式：全量 */
    public static final String MODE_FULL = "FULL";
    /** 同步模式：单条 */
    public static final String MODE_SINGLE = "SINGLE";

    /** 触发方式：手动 */
    public static final String TRIGGER_MANUAL = "MANUAL";
    /** 触发方式：自动 */
    public static final String TRIGGER_AUTO = "AUTO";

    /** 同步业务类型：物料 */
    public static final String SYNC_TYPE_MATERIAL = "MATERIAL";

    private KdSyncConstants() {
    }
}
