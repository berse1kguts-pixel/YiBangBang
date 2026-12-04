package com.ybb.mes.tenant.message.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 个人消息查收视图对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserMessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 查收记录ID (sys_biz_message_recipient.id)
     */
    private Long id;

    /**
     * 消息主键ID (sys_biz_message.id)
     */
    private Long messageId;

    /**
     * 业务类型 (如 TEAM_PLAN, QC_RECORD 等)
     */
    private String bizType;

    /**
     * 业务单据号 / ID
     */
    private String bizId;

    /**
     * 消息标题
     */
    private String title;

    /**
     * 固定流转消息内容
     */
    private String content;

    /**
     * 目标类型 (TEAM-班组 USER-个人)
     */
    private String targetType;

    /**
     * 目标对象名称快照
     */
    private String targetName;

    /**
     * 前端直达路由
     */
    private String routePath;

    /**
     * 发送人姓名
     */
    private String senderName;

    /**
     * 是否已读: 0-未读 1-已读
     */
    private Integer isRead;

    /**
     * 阅读时间
     */
    private LocalDateTime readTime;

    /**
     * 消息生成时间
     */
    private LocalDateTime createdTime;
}
