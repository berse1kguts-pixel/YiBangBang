package com.ybb.mes.common.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录用户上下文对象（令牌载荷）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户主键（平台用户 / 租户用户） */
    private Long userId;

    private String username;

    private String realName;

    /** 用户类型：PLATFORM-平台用户 TENANT-企业用户 */
    private String userType;

    /** 租户编号（仅企业用户） */
    private String tenantId;

    /** 租户名称（仅企业用户） */
    private String tenantName;

    /** 是否租户超级管理员 */
    private boolean admin;
}
