package com.ybb.mes.tenant.quality.model.entity;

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
 * 租户 AI 视觉质检模型配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("qc_ai_config")
public class QcAiConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 供应商类型: openai-compatible / mock */
    private String provider;

    /** 接口地址 */
    private String endpoint;

    /** API Key (AES加密存储) */
    private String apiKey;

    /** 模型名称 (如 qwen-vl-plus, qwen-vl-max, gpt-4o) */
    private String modelName;

    /** 自定义质检提示词模板 */
    private String promptTemplate;

    /** 是否启用AI质检: 1-启用 0-停用 */
    private Integer isEnabled;

    /** 超时时间(ms) */
    private Integer timeoutMs;

    /** 备注 */
    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
