package com.ybb.mes.adapter.kingdee.sdk.function;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.message.OutsideMsgRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.message.OutsideMsgSendRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.message.OutsideMsgSendResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 金蝶系统通用能力应用层。
 *
 * <p>第三方消息外推与其他接口一样走 Request/Response + KingdeeSdkClient 标准链路。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemApplication {

    private final KingdeeSdkClient sdkClient;

    /**
     * 第三方消息外推。
     *
     * @return 金蝶原始响应（业务层按 errcode 判断结果）
     */
    public JSONObject sendOutsideMsg(KingdeeConfig config, OutsideMsgRequest request) {
        if (config == null || request == null) {
            throw new BizException("金蝶配置或消息请求不能为空");
        }
        OutsideMsgSendRequest sdkRequest = new OutsideMsgSendRequest(request);
        OutsideMsgSendResponse response = sdkClient.execute(config, sdkRequest);
        if (response == null) {
            throw new BizException("金蝶第三方消息接口未返回数据");
        }
        // outside_msg 的成功码在根节点 errcode，返回完整响应供业务层判断。
        return JSON.parseObject(JSON.toJSONString(response));
    }
}
