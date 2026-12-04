package com.ybb.mes.common.cad;

/**
 * 华为云云商店「浩辰云图」CAD 网关协议常量池。
 *
 * <p>请求/响应字段名、返回码与任务状态收敛于此，平台端连通性探测与租户端转码 SDK 共用，
 * 杜绝硬编码与双端口径漂移。
 */
public final class WebCadProtocol {

    private WebCadProtocol() {
    }

    /** 业务返回码：成功 */
    public static final String RTN_CODE_SUCCESS = "0000000";

    /**
     * 任务结果查询专用网关（见接口手册 2.11：此域名为固定值）。
     *
     * <p>转码类接口走购买的 API 网关域名（如 2dviewer），而 {@code getTaskStatus}
     * 必须固定走 gstarcadsdk，二者不可混用。
     */
    public static final String TASK_STATUS_GATEWAY = "https://gstarcadsdk.apistore.huaweicloud.com/openapi/v1";

    /** 业务返回码：转换任务不存在（鉴权通过但 requestId 不存在，可作连通性探测的成功信号） */
    public static final String RTN_CODE_TASK_NOT_FOUND = "0000006";

    /** 转码任务状态：未开始 */
    public static final int TASK_STATUS_PENDING = 0;

    /** 转码任务状态：执行中 */
    public static final int TASK_STATUS_RUNNING = 1;

    /** 转码任务状态：已完成 */
    public static final int TASK_STATUS_DONE = 2;

    /** 任务结果码：成功 */
    public static final int TASK_RESULT_SUCCESS = 0;

    /** 转码结果轮询间隔（毫秒） */
    public static final long CONVERT_POLL_INTERVAL_MS = 1500L;

    /** 转码结果轮询最长等待（毫秒） */
    public static final long CONVERT_POLL_TIMEOUT_MS = 60_000L;
}
