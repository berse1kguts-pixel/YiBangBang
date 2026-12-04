package com.ybb.mes.adapter.kingdee.sdk.entity.material.detail;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 金蝶商品详情 - 附件分录实体
 */
@Data
public class MaterialDetailAttachment {

    /**
     * 附件面板 (暂时无用)
     */
    @JSONField(name = "panel")
    private String panel;

    /**
     * 附件地址
     */
    @JSONField(name = "url")
    private String url;
}
