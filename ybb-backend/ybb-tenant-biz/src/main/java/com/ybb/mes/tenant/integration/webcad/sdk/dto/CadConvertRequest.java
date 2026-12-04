package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.ybb.mes.common.cad.WebCadApiPaths;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * DWG 转 OCF 强类型请求（见接口手册 2.3）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CadConvertRequest extends WebCadRequest<CadConvertResponse> {

    public CadConvertRequest(CadConvertParams params) {
        if (params == null || params.getFileUrl() == null || params.getFileUrl().isBlank()) {
            throw new IllegalArgumentException("CAD 转码时 fileUrl 不能为空");
        }
        setApiName("DWG 转 OCF");
        setHttpMethod("POST");
        setRequestPath(WebCadApiPaths.CONVERT);
        setRequestBody(params);
    }
}
