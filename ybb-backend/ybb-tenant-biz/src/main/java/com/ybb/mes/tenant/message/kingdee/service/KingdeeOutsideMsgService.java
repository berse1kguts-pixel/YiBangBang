package com.ybb.mes.tenant.message.kingdee.service;

import java.util.List;

/**
 * 金蝶第三方消息外推服务接口
 */
public interface KingdeeOutsideMsgService {

    /**
     * 发送消息到金蝶消息中心与关联端 (APP/企微/钉钉)
     *
     * @param tenantId  MES 租户ID
     * @param title     消息标题
     * @param content   消息内容
     * @param receivers 接收人金蝶用户ID列表
     * @param channels  推送渠道（如 XXZX, APP, QYWX, DD，默认传 XXZX）
     * @return 是否调用成功
     */
    boolean sendOutsideMsg(String tenantId, String title, String content, List<String> receivers, List<String> channels);

    /**
     * 便捷发送：默认发送到金蝶消息中心(XXZX)与金蝶APP
     */
    boolean sendOutsideMsg(String tenantId, String title, String content, List<String> receivers);
}
