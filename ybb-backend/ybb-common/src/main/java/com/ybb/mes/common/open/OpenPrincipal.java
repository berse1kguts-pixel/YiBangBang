package com.ybb.mes.common.open;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

/**
 * OAuth 2.0 开放接口调用主体（Client Credentials）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenPrincipal implements Serializable {

    private static final long serialVersionUID = 1L;

    private String tenantId;

    private String clientId;

    private Set<String> scopes;

    public boolean hasScope(String scope) {
        return scopes != null && (scopes.contains(scope) || scopes.contains("*"));
    }
}
