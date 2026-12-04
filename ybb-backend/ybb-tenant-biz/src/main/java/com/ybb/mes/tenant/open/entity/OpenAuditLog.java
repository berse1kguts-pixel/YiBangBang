package com.ybb.mes.tenant.open.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据开放中心与 MCP 调用审计日志
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("open_audit_log")
public class OpenAuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private String clientId;

    private String channel;

    private String actionName;

    private String scope;

    private String paramsSummary;

    private Integer success;

    private Integer durationMs;

    private String errorMsg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdTime;
}
