package com.ybb.mes.tenant.quality.controller;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.quality.model.entity.QcAiConfig;
import com.ybb.mes.tenant.quality.service.QcAiConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 租户后台：AI 视觉质检大模型配置与联调接口
 */
@Tag(name = "质量管理 - AI视觉质检模型配置")
@RestController
@RequestMapping("/api/tenant/qc/ai-config")
@RequiredArgsConstructor
public class QcAiConfigController {

    private final QcAiConfigService qcAiConfigService;

    @Operation(summary = "获取本厂 AI 视觉质检模型配置")
    @GetMapping("/current")
    public R<Map<String, Object>> current() {
        String tenantId = AuthContext.tenantId();
        QcAiConfig config = qcAiConfigService.getOrCreateDefault(tenantId);
        return R.ok(toDetailMap(config));
    }

    @Operation(summary = "更新本厂 AI 视觉质检模型配置")
    @PutMapping("/current")
    public R<Map<String, Object>> update(@RequestBody QcAiConfigService.UpdateReq req) {
        String tenantId = AuthContext.tenantId();
        QcAiConfig updated = qcAiConfigService.updateConfig(tenantId, req);
        return R.ok(toDetailMap(updated));
    }

    @Operation(summary = "测试模型连通性与识别能力")
    @PostMapping("/test")
    public R<QcAiConfigService.TestResult> test(@RequestBody(required = false) QcAiConfigService.TestReq req) {
        String tenantId = AuthContext.tenantId();
        if (req == null) {
            req = new QcAiConfigService.TestReq();
        }
        return R.ok(qcAiConfigService.testConnection(tenantId, req));
    }

    private Map<String, Object> toDetailMap(QcAiConfig config) {
        String rawKey = qcAiConfigService.decryptApiKey(config);
        String maskedKey = "";
        if (StrUtil.isNotBlank(rawKey)) {
            maskedKey = rawKey.length() <= 8
                    ? "********"
                    : rawKey.substring(0, 4) + "****************" + rawKey.substring(rawKey.length() - 4);
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", config.getId());
        map.put("tenantId", config.getTenantId());
        map.put("provider", config.getProvider());
        map.put("endpoint", config.getEndpoint());
        map.put("apiKey", rawKey); // 供管理员查看与编辑
        map.put("maskedApiKey", maskedKey);
        map.put("hasApiKey", StrUtil.isNotBlank(rawKey));
        map.put("modelName", config.getModelName());
        map.put("promptTemplate", config.getPromptTemplate());
        map.put("isEnabled", config.getIsEnabled());
        map.put("timeoutMs", config.getTimeoutMs());
        map.put("remark", config.getRemark());
        map.put("createdTime", config.getCreatedTime());
        map.put("updatedTime", config.getUpdatedTime());
        return map;
    }
}
