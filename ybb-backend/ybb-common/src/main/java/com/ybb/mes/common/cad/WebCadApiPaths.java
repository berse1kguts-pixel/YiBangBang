package com.ybb.mes.common.cad;

/**
 * 华为云云商店「浩辰云图」CAD 网关接口路径常量池。
 *
 * <p>网关前缀见 {@link com.ybb.mes.common.cad.entity.CadConfig#DEFAULT_GATEWAY}。
 * 路径收敛在此，平台端连通性探测与租户端 SDK 共用，杜绝硬编码散落。
 */
public final class WebCadApiPaths {

    /** DWG/DXF -> OCF 转码（异步，返回 requestId） */
    public static final String CONVERT = "/dwgToOcf";

    /** 查询转码任务结果（按 requestId） */
    public static final String TASK_STATUS = "/getTaskStatus";

    private WebCadApiPaths() {
    }
}
