package com.ybb.mes.tenant.integration.webcad.sdk.function;

import com.ybb.mes.common.cad.WebCadProtocol;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadApi;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadConfig;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadPingResult;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertData;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertParams;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertRequest;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertResponse;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadTaskStatusRequest;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadTaskStatusResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * WebCAD SDK 应用门面。
 *
 * <p>浩辰云图转码为异步模型：先 {@code POST /dwgToOcf} 提交任务取得 {@code requestId}，
 * 再轮询 {@code POST /getTaskStatus} 直到任务完成并取回 {@code ocfUrl}。
 *
 * <p>纯 SDK：只编排报文与 SDK 客户端，不碰数据库、不读租户上下文、不是 Spring Bean。
 */
@Slf4j
public class CadApplication {

    private final WebCadApi api;

    public CadApplication() {
        this.api = new WebCadApi();
    }

    public CadApplication(WebCadApi api) {
        this.api = api;
    }

    /**
     * 发起 DWG -> OCF 转码并等待结果，返回含 OCF 预览地址的完整任务数据
     */
    public CadConvertData convert(WebCadConfig config, CadConvertParams params) {
        CadConvertResponse submit = api.execute(config, new CadConvertRequest(params));
        if (submit == null || !submit.isSuccess()) {
            String desc = submit == null ? "网关未返回数据" : submit.getErrorDescription();
            log.error("[WebCAD SDK] 转码任务提交失败: file={}, err={}", params.getFileName(), desc);
            throw new BizException("CAD 图纸转码任务提交失败: " + desc);
        }
        CadConvertData submitData = submit.getBizData();
        String requestId = submitData == null ? null : submitData.getRequestId();
        if (requestId == null || requestId.isBlank()) {
            throw new BizException("CAD 转码任务提交成功但网关未返回 requestId，请检查网关版本");
        }
        return awaitResult(config, requestId, params.getFileName());
    }

    /** 轮询任务结果直至完成或超时 */
    private CadConvertData awaitResult(WebCadConfig config, String requestId, String fileName) {
        long deadline = System.currentTimeMillis() + WebCadProtocol.CONVERT_POLL_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            CadTaskStatusResponse response = api.execute(config, new CadTaskStatusRequest(requestId));
            if (response == null || !response.isSuccess()) {
                String desc = response == null ? "网关未返回数据" : response.getErrorDescription();
                throw new BizException("查询 CAD 转码结果失败: " + desc);
            }
            CadConvertData data = response.getBizData();
            if (data != null && data.getStatus() != null
                    && data.getStatus() == WebCadProtocol.TASK_STATUS_DONE) {
                boolean resultOk = data.getResultCode() == null
                        || data.getResultCode() == WebCadProtocol.TASK_RESULT_SUCCESS;
                if (resultOk && data.resolveOcfUrl() != null) {
                    log.info("[WebCAD SDK] 转码成功 file={} requestId={} ocf={}",
                            fileName, requestId, data.getOcfUrl());
                    return data;
                }
                String reason = data.getResultMsg() == null || data.getResultMsg().isBlank()
                        ? "网关未返回 OCF 地址" : data.getResultMsg();
                throw new BizException("CAD 图纸转码失败：" + reason);
            }
            sleep(WebCadProtocol.CONVERT_POLL_INTERVAL_MS);
        }
        throw new BizException("CAD 图纸转码超时，请稍后在版师工作台刷新查看");
    }

    /** 轻量鉴权探测 */
    public WebCadPingResult ping(WebCadConfig config) {
        return api.ping(config);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException("CAD 图纸转码等待被中断");
        }
    }
}
