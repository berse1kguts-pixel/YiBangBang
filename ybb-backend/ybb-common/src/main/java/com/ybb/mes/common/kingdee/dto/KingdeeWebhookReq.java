package com.ybb.mes.common.kingdee.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 金蝶云星辰 Webhook 消息订阅请求体 (官方规范)
 */
@Data
public class KingdeeWebhookReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 账套ID (如 1586854476163801971) */
    private String accountId;

    /** 消息类型 (如 bd_material, 生产任务单等) */
    private String bizType;

    /** 操作类型: null (单个) 或 batch (批量) */
    private String operateType;

    /** 数据体 (Object 或 Array) */
    private Object data;

    /** 消息唯一ID */
    private String msgId;

    /** 操作类型: insert, update, delete */
    private String operation;

    /** 金蝶租户ID */
    private String tentantid;

    /** 时间戳 */
    private Long timestamp;

    /** 用户ID */
    private String userId;

    /** 用户名称 */
    private String userName;
}
