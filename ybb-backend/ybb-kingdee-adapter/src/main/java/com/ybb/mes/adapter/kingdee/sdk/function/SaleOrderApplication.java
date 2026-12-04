package com.ybb.mes.adapter.kingdee.sdk.function;

import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.detail.SalOrderDetailParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.detail.SalOrderDetailRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.detail.SalOrderDetailResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list.SalOrderListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list.SalOrderListRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list.SalOrderListResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 金蝶销售订单查询应用层。
 *
 * <p>销售订单详情用于生产任务关联订单展示；请求链路与 inventory.query 等标准接口一致。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SaleOrderApplication {

    private final KingdeeSdkClient sdkClient;

    /**
     * 按销售订单内码查询详情
     */
    public JSONObject detail(KingdeeConfig config, SalOrderDetailParams params) {
        if (config == null || params == null || params.getId() == null || params.getId().isBlank()) {
            throw new BizException("金蝶配置或销售订单 ID 不能为空");
        }
        SalOrderDetailRequest request = new SalOrderDetailRequest(params);
        SalOrderDetailResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("查询金蝶销售订单详情失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 按销售订单号分页查询
     */
    public JSONObject query(KingdeeConfig config, SalOrderListParams params) {
        if (config == null || params == null || params.getBillNo() == null || params.getBillNo().isBlank()) {
            throw new BizException("金蝶配置或销售订单号不能为空");
        }
        SalOrderListRequest request = new SalOrderListRequest(params);
        SalOrderListResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("查询金蝶销售订单列表失败: " + desc);
        }
        return response.getData();
    }
}
