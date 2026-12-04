package com.ybb.mes.tenant.open.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户数据开放与 MCP 应用凭证
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("open_app")
public class OpenApp implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private String appName;

    private String appType;

    private String clientId;

    private String clientSecret;

    private String scopes;

    private Integer status;

    private LocalDateTime lastUsedTime;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
