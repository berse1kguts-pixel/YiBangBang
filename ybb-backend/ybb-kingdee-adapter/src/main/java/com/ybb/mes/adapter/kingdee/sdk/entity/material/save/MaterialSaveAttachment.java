package com.ybb.mes.adapter.kingdee.sdk.entity.material.save;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品保存 - 附件地址分录 (AttachmentsUrl)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialSaveAttachment {

    /**
     * 附件地址
     */
    @JSONField(name = "url")
    private String url;
}
