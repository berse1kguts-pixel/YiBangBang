package com.ybb.mes.tenant.support;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.entity.auth.TokenResult;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 租户金蝶凭证加载器。
 *
 * <p>业务层负责读取账套配置、解密密钥并转换为 SDK 入参 KingdeeConfig，
 * ybb-kingdee-adapter 因此保持纯 SDK（零 DB、零租户上下文）。</p>
 *
 * <p>关键：加载前检查 app-token 是否过期，过期则调用 adapter 的统一授权门面换新票并落库，
 * 避免同步任务拿旧 token 调用金蝶报「JWT token has expired」。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KdCredentialProvider {

    private final KdConfigMapper kdConfigMapper;
    private final AesCrypto aesCrypto;
    private final KingdeeConnector kingdeeConnector;

    /** 提前 5 分钟视为过期，避免用临期 token 调用失败 */
    private static final long TOKEN_REUSE_MIN_MINUTES = 5;
    /** 兜底有效期：adapter 未返回过期秒数时按 23 小时估算 */
    private static final long TOKEN_TTL_HOURS = 23;

    public KingdeeConfig load(String tenantId) {
        KdConfig cfg = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                .eq(KdConfig::getTenantId, tenantId)
                .eq(KdConfig::getStatus, 1)
                .orderByDesc(KdConfig::getId)
                .last("LIMIT 1"));
        if (cfg == null) {
            throw new BizException("租户 [" + tenantId + "] 未配置或未启用金蝶服务");
        }
        cfg.setAppSecret(StrUtil.isBlank(cfg.getAppSecret()) ? "" : aesCrypto.decrypt(cfg.getAppSecret()));
        cfg.setSignSecret(StrUtil.isBlank(cfg.getSignSecret()) ? "" : aesCrypto.decrypt(cfg.getSignSecret()));
        cfg.setAccessToken(StrUtil.isBlank(cfg.getAccessToken()) ? null : aesCrypto.decrypt(cfg.getAccessToken()));

        if (isTokenExpired(cfg)) {
            refreshToken(cfg);
        }
        return SdkConfigAdapter.toKingdeeConfig(cfg);
    }

    private boolean isTokenExpired(KdConfig cfg) {
        if (!StrUtil.isNotBlank(cfg.getAccessToken())) {
            return true;
        }
        LocalDateTime expire = cfg.getTokenExpireTime();
        if (expire == null) {
            return true;
        }
        return expire.isBefore(LocalDateTime.now().plusMinutes(TOKEN_REUSE_MIN_MINUTES));
    }

    /**
     * 通过 adapter 授权门面向金蝶换取新的 app-token 并加密落库。
     * 本类只保留业务层职责：DB 读取、AES 加解密、过期判断与 token 持久化。
     */
    private synchronized void refreshToken(KdConfig cfg) {
        if (!StrUtil.isNotBlank(cfg.getSignSecret())) {
            throw new BizException("金蝶 token 已过期，且缺少签名密钥，请到租户管理「测试连接」重新授权");
        }

        TokenResult result = kingdeeConnector.auth().refreshToken(SdkConfigAdapter.toKingdeeConfig(cfg));
        if (result == null || !result.isSuccess() || StrUtil.isBlank(result.getAccessToken())) {
            String desc = result == null ? "" : result.getMessage();
            throw new BizException("刷新金蝶 token 失败：" + (StrUtil.isNotBlank(desc) ? desc : "金蝶未返回有效 token"));
        }

        String token = result.getAccessToken();
        long expiresIn = result.getExpiresIn() == null || result.getExpiresIn() <= 0
                ? TOKEN_TTL_HOURS * 60 * 60
                : result.getExpiresIn();
        LocalDateTime expireAt = LocalDateTime.now().plusSeconds(expiresIn);
        cfg.setAccessToken(token);
        cfg.setTokenExpireTime(expireAt);

        KdConfig upd = new KdConfig();
        upd.setId(cfg.getId());
        upd.setAccessToken(aesCrypto.encrypt(token));
        upd.setTokenExpireTime(expireAt);
        kdConfigMapper.updateById(upd);

        log.info("金蝶 app-token 已自动刷新，tenantId={}，有效期至 {}", cfg.getTenantId(), expireAt);
    }
}
