package com.ybb.mes.adapter.kingdee.sdk.entity.sys.message;

import com.ybb.mes.adapter.kingdee.sdk.entity.RawDataResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 金蝶第三方消息外推响应外层包装。
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class OutsideMsgSendResponse extends RawDataResponse {
}
