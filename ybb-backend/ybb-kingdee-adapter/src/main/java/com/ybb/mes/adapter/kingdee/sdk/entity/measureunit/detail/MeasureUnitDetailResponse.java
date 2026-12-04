package com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail;

import com.ybb.mes.adapter.kingdee.sdk.entity.BaseResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 金蝶计量单位详情响应外层包装（与 BomDetailResponse 同构）
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class MeasureUnitDetailResponse extends BaseResponse<MeasureUnitDetailData> {
}
