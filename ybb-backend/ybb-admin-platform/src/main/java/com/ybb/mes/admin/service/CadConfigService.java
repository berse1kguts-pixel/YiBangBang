package com.ybb.mes.admin.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.admin.model.dto.TenantCadConfigReq;
import com.ybb.mes.admin.model.vo.CadTestResult;
import com.ybb.mes.admin.model.vo.TenantCadConfigVO;
import com.ybb.mes.common.cad.WebCadApiPaths;
import com.ybb.mes.common.cad.WebCadProtocol;
import com.ybb.mes.common.cad.WebCadSigner;
import com.ybb.mes.common.cad.entity.CadConfig;
import com.ybb.mes.common.cad.mapper.CadConfigMapper;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.entity.SysTenant;
import com.ybb.mes.common.system.mapper.SysTenantMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 平台端 WebCAD 授权配置服务。
 *
 * <p>职责边界（对齐 docs/cad-config-and-pattern-collaboration-design-spec.md 第 7 章）：
 * 本类只负责 cad_config 的读写、密钥 AES 加解密与连通性探测；
 * 租户端的转码调用链在 {@code tenant/integration/webcad}，双端服务层互不调用，
 * 仅共用 common/cad 的实体与 Mapper。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CadConfigService {

    private final SysTenantMapper tenantMapper;
    private final CadConfigMapper cadConfigMapper;
    private final AesCrypto aesCrypto;

    /** 查询指定租户的 CAD 配置（密钥脱敏） */
    public TenantCadConfigVO get(Long id) {
        String tenantId = requireTenant(id);
        CadConfig config = findConfig(tenantId);

        TenantCadConfigVO vo = new TenantCadConfigVO();
        vo.setTenantId(tenantId);
        if (config == null) {
            vo.setAppKey("");
            vo.setAppSecret("");
            vo.setHasSecret(false);
            vo.setGatewayUrl(CadConfig.DEFAULT_GATEWAY);
            vo.setStatus(1);
            vo.setRemark("");
            return vo;
        }
        vo.setAppKey(StrUtil.nullToEmpty(config.getAppKey()));
        boolean hasSecret = StrUtil.isNotBlank(config.getAppSecret());
        vo.setHasSecret(hasSecret);
        vo.setAppSecret(hasSecret ? CadConfig.SECRET_PLACEHOLDER : "");
        vo.setGatewayUrl(StrUtil.isBlank(config.getGatewayUrl())
                ? CadConfig.DEFAULT_GATEWAY : config.getGatewayUrl());
        vo.setStatus(config.getStatus() == null ? 1 : config.getStatus());
        vo.setRemark(StrUtil.nullToEmpty(config.getRemark()));
        return vo;
    }

    /** 保存配置；appSecret 为空或占位符时保持历史密钥不变 */
    public void save(Long id, TenantCadConfigReq req) {
        String tenantId = requireTenant(id);
        CadConfig config = findConfig(tenantId);

        String incomingSecret = StrUtil.nullToEmpty(req.getAppSecret()).trim();
        boolean keepSecret = StrUtil.isBlank(incomingSecret)
                || CadConfig.SECRET_PLACEHOLDER.equals(incomingSecret);

        String gateway = StrUtil.isBlank(req.getGatewayUrl())
                ? CadConfig.DEFAULT_GATEWAY : req.getGatewayUrl().trim();

        if (config == null) {
            if (keepSecret) {
                throw new BizException("首次配置请填写授权密钥 AppSecret");
            }
            CadConfig fresh = CadConfig.builder()
                    .tenantId(tenantId)
                    .appKey(StrUtil.nullToEmpty(req.getAppKey()).trim())
                    .appSecret(aesCrypto.encrypt(incomingSecret))
                    .gatewayUrl(gateway)
                    .status(req.getStatus() == null ? 1 : req.getStatus())
                    .remark(StrUtil.nullToEmpty(req.getRemark()).trim())
                    .createdTime(LocalDateTime.now())
                    .updatedTime(LocalDateTime.now())
                    .build();
            cadConfigMapper.insert(fresh);
            return;
        }

        CadConfig upd = new CadConfig();
        upd.setId(config.getId());
        upd.setAppKey(StrUtil.nullToEmpty(req.getAppKey()).trim());
        upd.setAppSecret(keepSecret ? config.getAppSecret() : aesCrypto.encrypt(incomingSecret));
        upd.setGatewayUrl(gateway);
        upd.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        upd.setRemark(StrUtil.nullToEmpty(req.getRemark()).trim());
        upd.setUpdatedTime(LocalDateTime.now());
        cadConfigMapper.updateById(upd);
    }

    /**
     * 连通性探测：用表单中的 Key/Secret（未改密钥时回退库中密文）向网关发一个轻量鉴权 GET。
     *
     * <p>此处刻意不复用租户端 WebCadApi，保持 admin / tenant 服务层解耦；
     * 任何网络或鉴权异常都收敛为 fail 结果，不抛异常打断抽屉表单。
     */
    public CadTestResult test(Long id, TenantCadConfigReq req) {
        String tenantId = requireTenant(id);
        String gateway = StrUtil.isBlank(req.getGatewayUrl())
                ? CadConfig.DEFAULT_GATEWAY : req.getGatewayUrl().trim();
        String appKey = StrUtil.nullToEmpty(req.getAppKey()).trim();
        String secret = StrUtil.nullToEmpty(req.getAppSecret()).trim();

        if (StrUtil.isBlank(appKey)) {
            return CadTestResult.fail("请先填写服务接入Key AppKey", 0, gateway);
        }
        if (StrUtil.isBlank(secret) || CadConfig.SECRET_PLACEHOLDER.equals(secret)) {
            CadConfig stored = findConfig(tenantId);
            secret = stored == null ? "" : aesCrypto.decrypt(stored.getAppSecret());
        }
        if (StrUtil.isBlank(secret)) {
            return CadTestResult.fail("请先填写并保存授权密钥 AppSecret", 0, gateway);
        }

        String probeId = UUID.randomUUID().toString();
        String path = WebCadApiPaths.TASK_STATUS;
        // 任务结果查询固定走 gstarcadsdk，转码类接口才用租户配置的网关
        String apiUrl = trimTrailingSlash(WebCadProtocol.TASK_STATUS_GATEWAY) + path + "?requestId=" + probeId;
        long start = System.currentTimeMillis();
        try {
            String host = URI.create(apiUrl).getHost();
            String signedPath = URI.create(apiUrl).getPath();
            WebCadSigner.SignedHeaders signed = WebCadSigner.sign(
                    appKey, secret, "POST", host, signedPath, "requestId=" + probeId, new byte[0], Instant.now());

            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header(WebCadSigner.HEADER_SDK_DATE, signed.sdkDate())
                    .header(WebCadSigner.HEADER_AUTHORIZATION, signed.authorization())
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long cost = System.currentTimeMillis() - start;

            String raw = response.body();
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                return CadTestResult.fail("网关返回 " + describeGatewayError(status, raw), cost, apiUrl);
            }
            JSONObject json = StrUtil.isBlank(raw) ? null : JSONObject.parseObject(raw);
            String rtnCode = json == null ? null : json.getString("rtnCode");
            if (WebCadProtocol.RTN_CODE_SUCCESS.equals(rtnCode)
                    || WebCadProtocol.RTN_CODE_TASK_NOT_FOUND.equals(rtnCode)) {
                return CadTestResult.ok("连接成功，WebCAD 网关可达且凭据已受理", cost, apiUrl);
            }
            String msg = json == null ? null : json.getString("msg");
            return CadTestResult.fail("鉴权失败：网关返回 " + rtnCode + "，"
                    + StrUtil.nullToEmpty(msg), cost, apiUrl);
        } catch (Exception e) {
            log.warn("[WebCAD] 连通性探测失败 tenantId={} url={} err={}", tenantId, apiUrl, e.getMessage());
            return CadTestResult.fail("连接失败：" + e.getMessage(), System.currentTimeMillis() - start, apiUrl);
        }
    }

    /** 优先暴露 APIG 网关错误（error_msg），否则退回 HTTP 状态码 */
    private String describeGatewayError(int status, String raw) {
        if (raw != null && !raw.isBlank()) {
            try {
                JSONObject json = JSONObject.parseObject(raw);
                String errorMsg = json.getString("error_msg");
                String errorCode = json.getString("error_code");
                if (errorMsg != null && !errorMsg.isBlank()) {
                    return errorCode == null ? errorMsg : errorCode + " " + errorMsg;
                }
            } catch (Exception ignore) {
                // 非 JSON 错误体，退回状态码
            }
        }
        return "HTTP " + status;
    }

    private CadConfig findConfig(String tenantId) {
        return cadConfigMapper.selectOne(Wrappers.<CadConfig>lambdaQuery()
                .eq(CadConfig::getTenantId, tenantId)
                .orderByDesc(CadConfig::getId)
                .last("LIMIT 1"));
    }

    private String requireTenant(Long id) {
        SysTenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException("租户不存在");
        }
        return tenant.getTenantId();
    }

    private String trimTrailingSlash(String value) {
        return value == null ? CadConfig.DEFAULT_GATEWAY : value.replaceAll("/+$", "");
    }
}
