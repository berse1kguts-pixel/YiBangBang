package com.ybb.mes.admin.model.dto;

import lombok.Data;

/**
 * 租户 WebCAD 配置保存入参
 *
 * <p>appSecret 留空或传 {@code ******} 表示保持历史密钥不变。
 */
@Data
public class TenantCadConfigReq {

    /** 服务接入Key */
    private String appKey;

    /** 授权密钥（新值 / ****** / 空） */
    private String appSecret;

    /** API 网关地址 */
    private String gatewayUrl;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    private String remark;
}
