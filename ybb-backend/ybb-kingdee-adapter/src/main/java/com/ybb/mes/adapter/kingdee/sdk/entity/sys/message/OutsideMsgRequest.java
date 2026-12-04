package com.ybb.mes.adapter.kingdee.sdk.entity.sys.message;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 金蝶第三方消息外推请求体 (/jdy/v2/sys/outside_msg)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutsideMsgRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 推送渠道：XXZX(消息中心), APP(金蝶云APP), QYWX(企微), DD(钉钉) */
    @JSONField(name = "channel")
    private List<String> channel;

    /** 消息标题 */
    @JSONField(name = "title")
    private String title;

    /** 消息内容 */
    @JSONField(name = "content")
    private String content;

    /** 消息接收人列表（金蝶用户ID） */
    @JSONField(name = "receivers")
    private List<String> receivers;
}
