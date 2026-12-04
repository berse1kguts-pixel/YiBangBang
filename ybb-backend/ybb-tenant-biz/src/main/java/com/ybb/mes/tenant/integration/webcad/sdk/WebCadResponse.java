package com.ybb.mes.tenant.integration.webcad.sdk;

import com.alibaba.fastjson2.annotation.JSONField;
import com.ybb.mes.common.cad.WebCadProtocol;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 浩辰云图网关统一响应基类。
 *
 * <p>报文结构（见接口手册 2.x）：
 * <pre>
 * { "rtnCode": "0000000", "msg": "success", "ts": 1678261595720, "bizData": { ... } }
 * </pre>
 * status code 200 且 {@code rtnCode=0000000} 才表示业务成功；{@code bizData} 为具体业务数据。
 *
 * @param <T> 业务数据结构 (bizData)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebCadResponse<T> {

    /** 业务返回码，0000000 为成功 */
    @JSONField(name = "rtnCode")
    private String rtnCode;

    /** 返回说明 */
    @JSONField(name = "msg")
    private String msg;

    /** 服务端时间戳（毫秒） */
    @JSONField(name = "ts")
    private Long ts;

    /** 业务数据 */
    @JSONField(name = "bizData")
    private T bizData;

    /** 原始响应报文，供上层排查（不参与序列化） */
    @JSONField(serialize = false, deserialize = false)
    private String rawBody;

    public boolean isSuccess() {
        return WebCadProtocol.RTN_CODE_SUCCESS.equals(rtnCode);
    }

    public String getErrorDescription() {
        String detail = (msg == null || msg.isBlank()) ? "未知错误" : msg;
        return detail + "(rtnCode=" + rtnCode + ")";
    }
}
