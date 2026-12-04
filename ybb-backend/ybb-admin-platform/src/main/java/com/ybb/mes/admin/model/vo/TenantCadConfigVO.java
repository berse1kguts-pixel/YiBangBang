package com.ybb.mes.admin.model.vo;

import lombok.Data;

/**
 * 租户 WebCAD 配置详情（密钥脱敏返回）
 */
@Data
public class TenantCadConfigVO {

    private String tenantId;

    private String appKey;

    /** 已配置时返回 ****** */
    private String appSecret;

    private boolean hasSecret;

    private String gatewayUrl;

    private Integer status;

    private String remark;
}
