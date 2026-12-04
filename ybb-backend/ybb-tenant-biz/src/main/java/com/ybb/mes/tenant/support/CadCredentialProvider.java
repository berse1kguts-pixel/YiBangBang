package com.ybb.mes.tenant.support;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.cad.entity.CadConfig;
import com.ybb.mes.common.cad.mapper.CadConfigMapper;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.integration.webcad.sdk.WebCadConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 租户 WebCAD 凭证加载器（对标 KdCredentialProvider）。
 *
 * <p>配置读取与 AES 解密只收敛在这一处：解密后以运行时 WebCadConfig 传入 SDK，
 * 密文不出 provider；sdk 子包因此保持零 DB、零租户上下文。
 */
@Component
@RequiredArgsConstructor
public class CadCredentialProvider {

    private final CadConfigMapper cadConfigMapper;
    private final AesCrypto aesCrypto;

    /** 从当前登录上下文取租户编号并加载配置 */
    public WebCadConfig load() {
        return load(AuthContext.tenantId());
    }

    public WebCadConfig load(String tenantId) {
        CadConfig cfg = findEnabled(tenantId);
        if (cfg == null) {
            throw new BizException("租户 [" + tenantId + "] 未配置或未启用 WebCAD 在线看图服务，请联系平台管理员在「CAD配置」中开通");
        }
        String secret = StrUtil.isBlank(cfg.getAppSecret()) ? "" : aesCrypto.decrypt(cfg.getAppSecret()).trim();
        if (StrUtil.isBlank(cfg.getAppKey()) || StrUtil.isBlank(secret)) {
            throw new BizException("租户 [" + tenantId + "] 的 WebCAD AppKey / AppSecret 不完整");
        }
        return WebCadConfig.builder()
                .gatewayUrl(StrUtil.isBlank(cfg.getGatewayUrl())
                        ? CadConfig.DEFAULT_GATEWAY : cfg.getGatewayUrl().trim())
                .appKey(cfg.getAppKey().trim())
                .appSecret(secret)
                .build();
    }

    /** 是否已启用配置：供业务层决定「转码」还是「仅保存原图」的降级路径 */
    public boolean isConfigured(String tenantId) {
        return findEnabled(tenantId) != null;
    }

    private CadConfig findEnabled(String tenantId) {
        return cadConfigMapper.selectOne(Wrappers.<CadConfig>lambdaQuery()
                .eq(CadConfig::getTenantId, tenantId)
                .eq(CadConfig::getStatus, 1)
                .orderByDesc(CadConfig::getId)
                .last("LIMIT 1"));
    }
}
