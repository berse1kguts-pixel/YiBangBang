package com.ybb.mes.adapter.kingdee.sdk.entity.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 金蝶 Token 获取响应结果 (纯 SDK DTO)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否成功换取 */
    private boolean success;

    /** 访问令牌 app-token */
    private String accessToken;

    /** 有效期（秒） */
    private Long expiresIn;

    /** 错误码 */
    private Integer code;

    /** 错误信息 */
    private String message;
}
