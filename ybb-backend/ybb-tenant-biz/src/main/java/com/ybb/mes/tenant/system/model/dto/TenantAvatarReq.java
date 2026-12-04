package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TenantAvatarReq {

    @NotBlank(message = "请上传头像")
    private String avatar;
}
