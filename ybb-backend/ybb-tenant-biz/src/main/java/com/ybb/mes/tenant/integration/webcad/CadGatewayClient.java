package com.ybb.mes.tenant.integration.webcad;

import com.ybb.mes.tenant.integration.webcad.sdk.WebCadConfig;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadPingResult;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertData;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertParams;
import com.ybb.mes.tenant.integration.webcad.sdk.function.CadApplication;
import org.springframework.stereotype.Component;

/**
 * WebCAD 对外访问接口（对标金蝶 KingdeeConnector 的 MaterialOperations 门面）。
 *
 * <p>controller / service 只依赖本类与 {@link CadPreviewService}，不直接触碰 SDK 报文类；
 * 本类持有纯 SDK 门面 {@link CadApplication}，不引入任何 Mapper 或租户上下文。
 */
@Component
public class CadGatewayClient {

    private final CadApplication application = new CadApplication();

    /** 发起 DWG/DXF -> OCF 转码，返回可直接嵌入网页预览的地址 */
    public String convert(WebCadConfig config, CadConvertParams params) {
        CadConvertData data = application.convert(config, params);
        return data.resolveOcfUrl();
    }

    /** 轻量鉴权探测 */
    public WebCadPingResult ping(WebCadConfig config) {
        return application.ping(config);
    }
}
