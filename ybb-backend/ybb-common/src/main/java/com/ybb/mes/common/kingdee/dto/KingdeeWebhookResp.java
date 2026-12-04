package com.ybb.mes.common.kingdee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 金蝶云星辰 Webhook 响应体 (官方规范必须严格匹配)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KingdeeWebhookResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 返回码，0 表示成功 */
    private String errcode;

    /** 返回信息 */
    private String description;

    /** data 参数 */
    private RespData data;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RespData implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 0 表示处理成功，非 0 表示失败 */
        private String status;
        /** 返回信息 */
        private String msg;
        /** type: 如 bd_material */
        private String type;
    }

    public static KingdeeWebhookResp success(String bizType) {
        return KingdeeWebhookResp.builder()
                .errcode("0")
                .description("success")
                .data(RespData.builder()
                        .status("0")
                        .msg("success")
                        .type(bizType != null ? bizType : "")
                        .build())
                .build();
    }

    public static KingdeeWebhookResp fail(String bizType, String msg) {
        return KingdeeWebhookResp.builder()
                .errcode("500")
                .description(msg)
                .data(RespData.builder()
                        .status("-1")
                        .msg(msg)
                        .type(bizType != null ? bizType : "")
                        .build())
                .build();
    }
}
