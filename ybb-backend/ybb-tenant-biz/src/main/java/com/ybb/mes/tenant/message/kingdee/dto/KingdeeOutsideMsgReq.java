package com.ybb.mes.tenant.message.kingdee.dto;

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
public class KingdeeOutsideMsgReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 推送渠道，如: ["XXZX", "APP"]，目前支持：XXZX(消息中心), APP(金蝶云APP), QYWX(企微), DD(钉钉) */
    private List<String> channel;

    /** 消息标题 */
    private String title;

    /** 消息内容 */
    private String content;

    /** 消息接收人列表 (金蝶用户ID) */
    private List<String> receivers;
}
