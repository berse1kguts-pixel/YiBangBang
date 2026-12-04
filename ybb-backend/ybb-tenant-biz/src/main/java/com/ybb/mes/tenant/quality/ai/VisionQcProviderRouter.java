package com.ybb.mes.tenant.quality.ai;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.tenant.quality.model.entity.QcAiConfig;
import com.ybb.mes.tenant.quality.service.QcAiConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 视觉质检多 Provider 路由器（支持租户动态配置直通大模型）
 */
@Slf4j
@Component
public class VisionQcProviderRouter {

    private final Map<String, VisionQcProvider> providerMap;
    private final QcAiConfigService qcAiConfigService;

    @Value("${ybb.qc.ai.provider:mock}")
    private String defaultProviderCode;

    public VisionQcProviderRouter(List<VisionQcProvider> providers, @Lazy QcAiConfigService qcAiConfigService) {
        this.qcAiConfigService = qcAiConfigService;
        this.providerMap = providers.stream()
                .collect(Collectors.toMap(
                        p -> p.providerCode().toLowerCase(),
                        Function.identity(),
                        (a, b) -> a
                ));
    }

    public VisionQcResult analyze(VisionQcRequest request) {
        String code = defaultProviderCode;

        // 优先读取租户配置
        if (qcAiConfigService != null && StrUtil.isNotBlank(request.getTenantId())) {
            try {
                QcAiConfig tenantConfig = qcAiConfigService.getOrCreateDefault(request.getTenantId());
                if (tenantConfig.getIsEnabled() != null && tenantConfig.getIsEnabled() == 1) {
                    // 若启用了并且指定了 provider，直接路由到租户指定的真实模型 Provider
                    if (StrUtil.isNotBlank(tenantConfig.getProvider())) {
                        code = tenantConfig.getProvider().trim().toLowerCase();
                    }
                } else {
                    // 未启用 AI 质检模型：不自动判定放行，转后台人工查验
                    return VisionQcResult.builder()
                            .providerCode("disabled")
                            .inspectResult(null)
                            .score(null)
                            .summary("[AI视觉质检·未启用] 照片凭证已归档，当前未开启大模型判定，请在质检台账人工判定。")
                            .success(false)
                            .build();
                }
            } catch (Exception e) {
                log.warn("读取租户视觉质检配置失败: {}", e.getMessage());
            }
        }

        code = StrUtil.blankToDefault(code, "mock").trim().toLowerCase();
        VisionQcProvider provider = providerMap.get(code);
        if (provider == null) {
            log.warn("未找到指定的视觉质检 Provider [{}]，自动回退至 mock", code);
            provider = providerMap.get("mock");
        }
        if (provider == null) {
            return VisionQcResult.builder()
                    .providerCode("none")
                    .inspectResult(null)
                    .score(null)
                    .summary("[AI视觉质检·无可用引擎] 照片已归档，请在质检台账人工判定。")
                    .success(false)
                    .build();
        }
        return provider.analyze(request);
    }
}
