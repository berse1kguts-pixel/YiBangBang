package com.ybb.mes.adapter.kingdee.sdk.entity;

import com.alibaba.fastjson2.JSONObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 金蝶原始 JSON data 响应包装。
 *
 * <p>用于字段由账套自定义、暂时无法完全强类型化的接口。
 * 请求链路仍走标准 BaseRequest + KingdeeSdkClient，只有 data 保留 JSONObject，
 * 避免各 Application 绕过标准执行器直接调用通用 HTTP Client。</p>
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class RawDataResponse extends BaseResponse<JSONObject> {
}
