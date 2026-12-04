package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 企业信息保存请求（企业名称由平台端统一维护，不在此修改）
 */
@Data
public class TenantInfoReq {

    /** 企业 LOGO（base64 data URL），传空表示不保留 */
    private String logo;

    @Size(max = 50, message = "联系人不能超过 50 个字符")
    private String contactName;

    @Size(max = 32, message = "联系电话不能超过 32 个字符")
    private String contactPhone;

    @Size(max = 100, message = "企业邮箱不能超过 100 个字符")
    private String email;

    @Size(max = 200, message = "企业地址不能超过 200 个字符")
    private String address;

    @Size(max = 500, message = "企业简介不能超过 500 个字符")
    private String intro;
}
