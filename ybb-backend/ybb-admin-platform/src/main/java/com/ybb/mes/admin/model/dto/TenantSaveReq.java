package com.ybb.mes.admin.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TenantSaveReq {

    @NotBlank(message = "请输入企业名称")
    @Size(max = 100, message = "企业名称不能超过 100 个字符")
    private String tenantName;

    /** 租户超管初始密码，不填默认 123456 */
    @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
    private String adminPassword;

    private String remark;

    @NotNull(message = "请选择状态")
    private Integer status;
}
