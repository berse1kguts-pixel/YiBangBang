package com.ybb.mes.adapter.kingdee.sdk.entity.material.query;

import com.ybb.mes.adapter.kingdee.sdk.constant.ApiConstants;

/**
 * 商品档案 JSON 兼容查询路径。
 *
 * <p>用于商品同步这种字段覆盖面极广、暂未完全强类型化的场景；
 * 真实 API path 仍由 adapter 内部常量池管理，业务层不得硬编码。</p>
 */
public enum MaterialQueryPath {

    MATERIAL_DETAIL(ApiConstants.MATERIAL_DETAIL_PATH),
    MATERIAL_LIST(ApiConstants.MATERIAL_LIST_PATH),
    MATERIAL_GROUP(ApiConstants.MATERIAL_GROUP_PATH),
    AUX_TYPE(ApiConstants.AUX_TYPE_PATH),
    AUX_ATTRIBUTE(ApiConstants.AUX_ATTRIBUTE_PATH);

    private final String path;

    MaterialQueryPath(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
