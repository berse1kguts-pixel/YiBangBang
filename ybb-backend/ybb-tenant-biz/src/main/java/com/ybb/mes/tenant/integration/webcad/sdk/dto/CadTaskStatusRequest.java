package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.ybb.mes.common.cad.WebCadApiPaths;
import com.ybb.mes.common.cad.WebCadProtocol;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

/**
 * 查询转码任务结果强类型请求（见接口手册 2.11）。
 *
 * <p>接口约定：POST，参数走 URL Query {@code requestId=xxx}，无请求体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CadTaskStatusRequest extends WebCadRequest<CadTaskStatusResponse> {

    public CadTaskStatusRequest(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("查询转码结果时 requestId 不能为空");
        }
        setApiName("查询转码任务结果");
        setHttpMethod("POST");
        setRequestPath(WebCadApiPaths.TASK_STATUS);
        setGatewayUrl(WebCadProtocol.TASK_STATUS_GATEWAY);
        setQueryParams(Map.of("requestId", requestId));
    }
}
