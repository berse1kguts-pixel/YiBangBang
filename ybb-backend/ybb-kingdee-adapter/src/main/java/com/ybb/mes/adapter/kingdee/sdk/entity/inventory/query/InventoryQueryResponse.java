package com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query;

import com.ybb.mes.adapter.kingdee.sdk.entity.BaseResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 金蝶即时库存查询响应外层包装（与 BomQueryResponse 同构）
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InventoryQueryResponse extends BaseResponse<InventoryQueryData> {
}
