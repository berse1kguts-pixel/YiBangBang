package com.ybb.mes.tenant.system.model.vo;

import lombok.Data;

/**
 * 企业信息
 */
@Data
public class TenantInfoVO {

    private String tenantId;

    private String tenantName;

    /** 企业 LOGO（base64 data URL） */
    private String logo;

    private String contactName;

    private String contactPhone;

    private String email;

    private String address;

    private String intro;
}
