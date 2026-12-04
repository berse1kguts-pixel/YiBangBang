package com.ybb.mes.tenant.message.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 业务流转消息传输对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BizMessageDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 租户ID (可选，非登录态如 Webhook 触发时指定)
     */
    private String tenantId;

    /**
     * 业务类型标识 (如 TEAM_PLAN, DEV_DESIGN, QC_RECORD 等)
     */
    private String bizType;

    /**
     * 业务单据ID / 业务唯一键 (如 batchId, moNumber 等)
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
     * 前端跳转路由 (如: /app/production/team-plan?batchNo=xxx)
     */
    private String routePath;
}
