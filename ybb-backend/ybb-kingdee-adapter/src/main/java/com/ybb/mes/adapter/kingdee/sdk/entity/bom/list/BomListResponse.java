package com.ybb.mes.adapter.kingdee.sdk.entity.bom.list;

import com.ybb.mes.adapter.kingdee.sdk.entity.BaseResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶 BOM 列表查询响应实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BomListResponse extends BaseResponse<BomListData> {
}
