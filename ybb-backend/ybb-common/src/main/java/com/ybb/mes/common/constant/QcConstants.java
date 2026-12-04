package com.ybb.mes.common.constant;

/**
 * 质检相关固定码值与默认值。
 */
public final class QcConstants {

    /** 检验类型：进料检 */
    public static final String INSPECT_INCOMING = "INCOMING";
    /** 检验类型：巡回检 */
    public static final String INSPECT_PATROL = "PATROL";
    /** 检验类型：末件/成品检 */
    public static final String INSPECT_FINAL = "FINAL";
    /** 检验类型：首件检 */
    public static final String INSPECT_FIRST = "FIRST";

    /** 计划类型：按款 */
    public static final String PLAN_STYLE = "STYLE";
    /** 计划类型：按工序 */
    public static final String PLAN_PROCESS = "PROCESS";
    /** 计划类型：按类别 */
    public static final String PLAN_CATEGORY = "CATEGORY";

    /** 抽样方式：按比例 */
    public static final String SAMPLE_PERCENT = "PERCENT";

    /** 缺陷等级：致命 */
    public static final String GRADE_CRITICAL = "CRITICAL";
    /** 缺陷等级：严重 */
    public static final String GRADE_MAJOR = "MAJOR";
    /** 缺陷等级：轻微 */
    public static final String GRADE_MINOR = "MINOR";

    /** 返修状态：无需返修 */
    public static final String REWORK_NONE = "NONE";

    /** AI 质检状态：未启用 */
    public static final String AI_STATUS_NONE = "NONE";
    /** AI 质检状态：排队中 */
    public static final String AI_STATUS_PENDING = "PENDING";
    /** AI 质检状态：识别中 */
    public static final String AI_STATUS_PROCESSING = "PROCESSING";
    /** AI 质检状态：识别成功 */
    public static final String AI_STATUS_SUCCESS = "SUCCESS";
    /** AI 质检状态：识别失败待人工 */
    public static final String AI_STATUS_FAILED = "FAILED";
    /** AI 质检状态：已人工判定（最高优先级，AI 结果不得覆盖） */
    public static final String AI_STATUS_MANUAL = "MANUAL";

    /** AI质检最大重试次数 */
    public static final int MAX_AI_RETRY_COUNT = 3;

    /** 默认质检工段：包装/成衣终检 */
    public static final String STAGE_PACK = "PACK";

    /** 检验方法：目测 */
    public static final String CHECK_METHOD_VISUAL = "VISUAL";
    /** 检验方法：量测 */
    public static final String CHECK_METHOD_MEASURE = "MEASURE";
    /** 检验方法：触摸 */
    public static final String CHECK_METHOD_TOUCH = "TOUCH";
    /** 检验方法：测试 */
    public static final String CHECK_METHOD_TEST = "TEST";

    /** 默认检验方法 */
    public static final String DEFAULT_CHECK_METHOD = CHECK_METHOD_VISUAL;
    /** 默认质检类别（无法识别时） */
    public static final String DEFAULT_CATEGORY = "GEN";
    /** 默认抽样比例（%） */
    public static final int DEFAULT_SAMPLE_RATE = 10;
    /** 默认固定抽样数 */
    public static final int DEFAULT_FIXED_SAMPLE_QTY = 5;
    /** 默认 AQL 标准 */
    public static final String DEFAULT_AQL_STANDARD = "AQL_2_5";
    /** 默认启用状态 */
    public static final int DEFAULT_ENABLED_STATUS = 1;
    public static final String REWORK_PENDING = "";

    private QcConstants() {
    }
}
