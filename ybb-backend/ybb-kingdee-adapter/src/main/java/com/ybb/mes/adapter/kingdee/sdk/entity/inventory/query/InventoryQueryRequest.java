package com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶即时库存查询强类型请求（与 BomQueryRequest 同构）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryQueryRequest extends BaseRequest<InventoryQueryResponse> {

    public InventoryQueryRequest(InventoryQueryParams params) {
        setApiName("查询即时库存明细");
        setHttpMethod("GET");
        setRequestPath(ApiConstants.INV_INVENTORY_IMS_PATH);
        setQueryParams(params != null ? params : new InventoryQueryParams());
    }

    public InventoryQueryRequest() {
        this(new InventoryQueryParams());
    }
}
