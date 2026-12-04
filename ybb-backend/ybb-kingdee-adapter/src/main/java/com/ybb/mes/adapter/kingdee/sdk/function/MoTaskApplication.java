package com.ybb.mes.adapter.kingdee.sdk.function;

import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail.MoTaskDetailParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail.MoTaskDetailRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail.MoTaskDetailResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.query.MoTaskQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.query.MoTaskQueryRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.query.MoTaskQueryResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 金蝶生产任务单查询应用层。
 *
 * <p>与 BOM / 库存 / 商品标准接口同构：Params + Request + Response + SDK Client。
 * 任务单同步为兼容各账套自定义字段，响应 data 仍保留原始 JSONObject。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoTaskApplication {

    private final KingdeeSdkClient sdkClient;

    /**
     * 分页查询生产任务单列表
     */
    public JSONObject query(KingdeeConfig config, MoTaskQueryParams params) {
        if (config == null) {
            throw new BizException("金蝶配置不能为空");
        }
        MoTaskQueryRequest request = new MoTaskQueryRequest(params);
        MoTaskQueryResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("查询金蝶生产任务单失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 查询生产任务单详情
     */
    public JSONObject detail(KingdeeConfig config, MoTaskDetailParams params) {
        if (config == null || params == null || params.getId() == null || params.getId().isBlank()) {
            throw new BizException("金蝶配置或任务单 ID 不能为空");
        }
        MoTaskDetailRequest request = new MoTaskDetailRequest(params);
        MoTaskDetailResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("查询金蝶生产任务单详情失败: " + desc);
        }
        return response.getData();
    }
}
