package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;
import com.ybb.mes.adapter.kingdee.sdk.entity.BaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 金蝶商品保存（新增 / 修改）强类型请求
 * 请求方式 POST，报文体为 {@link MaterialSaveParams}
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialSaveRequest extends BaseRequest<MaterialSaveResponse> {

    public MaterialSaveRequest(MaterialSaveParams params) {
        if (params == null || params.getName() == null || params.getName().isBlank()) {
            throw new IllegalArgumentException("保存金蝶商品时，商品名称 name 不能为空");
        }
        if (params.getBaseUnitId() == null || params.getBaseUnitId().isBlank()) {
            throw new IllegalArgumentException("保存金蝶商品时，计量单位 base_unit_id 不能为空");
        }
        setApiName("保存商品物料");
        setHttpMethod("POST");
        setRequestPath(ApiConstants.MATERIAL_SAVE_PATH);
        setRequestBody(params);
    }
}
