package com.ybb.mes.tenant.message.kingdee.dto;

/**
 * 金蝶云星辰 Webhook 响应体 (向下兼容继承)
 */
public class KingdeeWebhookResp extends com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp {
    private static final long serialVersionUID = 1L;

    public static KingdeeWebhookResp success(String bizType) {
        com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp src = com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp.success(bizType);
        KingdeeWebhookResp resp = new KingdeeWebhookResp();
        resp.setErrcode(src.getErrcode());
        resp.setDescription(src.getDescription());
        resp.setData(src.getData());
        return resp;
    }

    public static KingdeeWebhookResp fail(String bizType, String msg) {
        com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp src = com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp.fail(bizType, msg);
        KingdeeWebhookResp resp = new KingdeeWebhookResp();
        resp.setErrcode(src.getErrcode());
        resp.setDescription(src.getDescription());
        resp.setData(src.getData());
        return resp;
    }
}
