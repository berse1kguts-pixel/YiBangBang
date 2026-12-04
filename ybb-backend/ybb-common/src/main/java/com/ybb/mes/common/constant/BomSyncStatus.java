package com.ybb.mes.common.constant;

/**
 * 金蝶 BOM 同步状态与工艺绑定状态。
 */
public final class BomSyncStatus {

    /** 未同步 */
    public static final String NOT_SYNCED = "NOT_SYNCED";
    /** 已是最新 */
    public static final String UP_TO_DATE = "UP_TO_DATE";
    /** 已过期（源单有更新） */
    public static final String OUTDATED = "OUTDATED";

    /** 工艺已绑定 */
    public static final String ROUTING_BOUND = "BOUND";
    /** 工艺未绑定 */
    public static final String ROUTING_UNBOUND = "UNBOUND";
    /** 工艺待复核 */
    public static final String ROUTING_NEED_REVIEW = "NEED_REVIEW";

    private BomSyncStatus() {
    }
}
