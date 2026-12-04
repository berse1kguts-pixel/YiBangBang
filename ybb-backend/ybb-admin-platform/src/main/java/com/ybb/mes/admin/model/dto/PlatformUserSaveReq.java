package com.ybb.mes.admin.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PlatformUserSaveReq {

    @NotBlank(message = "请输入账号")
    @Size(min = 2, max = 50, message = "账号长度需在 2-50 位之间")
    private String username;

    @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
    private String password;

    @NotBlank(message = "请输入姓名")
    private String realName;

    private String phone;

    private Integer status;
}
