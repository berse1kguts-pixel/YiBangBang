package com.ybb.mes.tenant.message.model.entity;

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
 * 业务流转消息主表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_biz_message")
public class SysBizMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private String bizType;

    private String bizId;

    private String title;

    private String content;

    private String targetType;

    private Long targetId;

    private String targetName;

    private String routePath;

    private Long senderId;

    private String senderName;

    private LocalDateTime createdTime;
}
