package com.ybb.mes.tenant.message.service;

import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.model.dto.MessageTarget;

/**
 * 业务消息生产契约接口
 * 供各业务类（如排产、质检、研发设计）实现与触发消息投递
 */
public interface BizMessageProducer {

    /**
     * 业务唯一标识（如 TEAM_PLAN, QC_RECORD, DEV_DESIGN 等）
     */
    String getBizType();

    /**
     * 发送业务流转消息
     *
     * @param target  消息接收对象（必须明确设置：班组 TEAM 或 个人 USER）
     * @param message 消息内容与上下文（标题、固定文案、业务关联键、跳转路由等）
     */
    void sendBizMessage(MessageTarget target, BizMessageDTO message);
}
