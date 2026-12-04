package com.ybb.mes.adapter.kingdee.sdk.function;

import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryPath;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 商品档案 JSON 兼容查询应用层。
 *
 * <p>与 BOM / 库存 / 商品强类型查询使用同一条 BaseRequest + KingdeeSdkClient 链路；
 * data 保留 JSONObject 是为了兼容各租户自定义字段，避免同步逻辑丢字段。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaterialQueryApplication {

    private final KingdeeSdkClient sdkClient;

    public JSONObject get(KingdeeConfig config, MaterialQueryPath api, MaterialQueryParams params) {
        if (config == null || api == null) {
            throw new BizException("金蝶配置或商品查询接口不能为空");
        }
        MaterialQueryRequest request = new MaterialQueryRequest(api, params);
        MaterialQueryResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("金蝶接口[" + api.path() + "]调用失败: " + desc);
        }
        return response.getData();
    }
}
