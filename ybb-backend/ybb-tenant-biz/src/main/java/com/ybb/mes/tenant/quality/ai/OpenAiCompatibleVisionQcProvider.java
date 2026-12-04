package com.ybb.mes.tenant.quality.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.tenant.quality.model.entity.QcAiConfig;
import com.ybb.mes.tenant.quality.service.QcAiConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 标准 OpenAI Chat Completions Vision 协议兼容实现
 * <p>
 * 支持通义千问 (qwen-vl)、豆包视觉、DeepSeek、OpenAI GPT-4o 等主流多模态视觉接口，
 * 支持租户级动态配置与内网实拍图片自动转 Base64 传输。
 */
@Slf4j
@Component
@RequiredArgsConstructor(onConstructor_ = {@Lazy})
public class OpenAiCompatibleVisionQcProvider implements VisionQcProvider {

    private static final String DEFAULT_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final int IMMEDIATE_RETRY_MAX_ATTEMPTS = 2;
    private static final long IMMEDIATE_RETRY_BACKOFF_MS = 2000L;
    private static final int HTTP_FORBIDDEN = 403;
    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final int HTTP_SERVER_ERROR_MIN = 500;

    @Lazy
    private final QcAiConfigService qcAiConfigService;

    @Value("${ybb.qc.ai.endpoint:https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions}")
    private String defaultEndpoint;

    @Value("${ybb.qc.ai.api-key:}")
    private String defaultApiKey;

    @Value("${ybb.qc.ai.model:qwen-vl-plus}")
    private String defaultModel;

    @Value("${ybb.qc.ai.timeout-ms:25000}")
    private int defaultTimeoutMs;

    @Override
    public String providerCode() {
        return "openai-compatible";
    }

    @Override
    public VisionQcResult analyze(VisionQcRequest request) {
        // 获取当前租户配置与已解密密钥
        QcAiConfig tenantConfig = null;
        String resolvedKey = defaultApiKey;
        if (qcAiConfigService != null && StrUtil.isNotBlank(request.getTenantId())) {
            try {
                tenantConfig = qcAiConfigService.getOrCreateDefault(request.getTenantId());
                String decrypted = qcAiConfigService.decryptApiKey(tenantConfig);
                if (StrUtil.isNotBlank(decrypted)) {
                    resolvedKey = decrypted;
                }
            } catch (Exception e) {
                log.warn("获取租户 AI 质检配置失败，使用系统默认配置: {}", e.getMessage());
            }
        }

        return analyzeWithResolvedConfig(request, tenantConfig, resolvedKey);
    }

    public VisionQcResult analyzeWithResolvedConfig(VisionQcRequest request, QcAiConfig tenantConfig, String apiKey) {
        String endpoint = tenantConfig != null && StrUtil.isNotBlank(tenantConfig.getEndpoint())
                ? tenantConfig.getEndpoint().trim() : defaultEndpoint;
        String model = tenantConfig != null && StrUtil.isNotBlank(tenantConfig.getModelName())
                ? tenantConfig.getModelName().trim() : defaultModel;
        int timeoutMs = tenantConfig != null && tenantConfig.getTimeoutMs() != null && tenantConfig.getTimeoutMs() > 0
                ? tenantConfig.getTimeoutMs() : defaultTimeoutMs;

        if (StrUtil.isBlank(apiKey)) {
            log.warn("OpenAI兼容视觉模型未配置 API Key，转人工查验");
            return VisionQcResult.builder()
                    .providerCode(providerCode())
                    .inspectResult(null) // 未判定，交后台人工查验，严禁自动放行
                    .score(null)
                    .summary("[AI视觉质检·待配置密钥] 照片已留存，请在「数据开放与AI中心」配置 API Key，或在质检台账人工判定。")
                    .success(false)
                    .build();
        }

        try {
            JSONArray contentArr = new JSONArray();
            contentArr.add(new JSONObject()
                    .set("type", "text")
                    .set("text", buildPrompt(request, tenantConfig)));

            List<String> photos = request.getPhotoUrls();
            if (photos != null) {
                for (String url : photos) {
                    if (StrUtil.isNotBlank(url)) {
                        // 若为局域网/开发环境图片，转换为 Base64 Data URI，防止公网大模型拉图报 400
                        String dataUri = qcAiConfigService != null
                                ? qcAiConfigService.toDataUriOrUrl(url)
                                : url;
                        contentArr.add(new JSONObject()
                                .set("type", "image_url")
                                .set("image_url", new JSONObject().set("url", dataUri)));
                    }
                }
            }

            JSONObject body = new JSONObject()
                    .set("model", model)
                    .set("temperature", 0.2)
                    .set("messages", new JSONArray().put(
                            new JSONObject()
                                    .set("role", "user")
                                    .set("content", contentArr)
                    ));

            String lastErr = null;
            for (int attempt = 0; attempt <= IMMEDIATE_RETRY_MAX_ATTEMPTS; attempt++) {
                if (attempt > 0) {
                    try {
                        Thread.sleep(IMMEDIATE_RETRY_BACKOFF_MS * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return failResult("视觉质检重试被中断");
                    }
                }
                try (HttpResponse resp = HttpRequest.post(endpoint)
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .header("User-Agent", DEFAULT_USER_AGENT)
                        .body(body.toString())
                        .timeout(timeoutMs)
                        .execute()) {

                    if (!resp.isOk()) {
                        int status = resp.getStatus();
                        String errBody = StrUtil.maxLength(resp.body(), 200);
                        lastErr = "HTTP " + status + " " + errBody;
                        log.warn("视觉质检模型调用返回异常状态 {}(attempt={}): {}", status, attempt + 1, errBody);
                        boolean retryable = status == HTTP_FORBIDDEN
                                || status == HTTP_TOO_MANY_REQUESTS
                                || status >= HTTP_SERVER_ERROR_MIN;
                        if (retryable && attempt < IMMEDIATE_RETRY_MAX_ATTEMPTS) {
                            continue;
                        }
                        return failResult(lastErr);
                    }
                    JSONObject json = JSONUtil.parseObj(resp.body());
                    String reply = json.getByPath("choices[0].message.content", String.class);
                    // 推理型模型（deepseek-r1/v4.1 等）可能把结论放 reasoning_content，兜底取一次
                    if (StrUtil.isBlank(reply)) {
                        reply = json.getByPath("choices[0].message.reasoning_content", String.class);
                    }
                    return parseModelReply(reply, model);
                } catch (Exception reqEx) {
                    lastErr = reqEx.getMessage();
                    log.warn("视觉质检模型调用异常(attempt={}): {}", attempt + 1, lastErr);
                    if (attempt < IMMEDIATE_RETRY_MAX_ATTEMPTS) {
                        continue;
                    }
                }
            }
            return failResult(lastErr);
        } catch (Exception e) {
            log.warn("视觉质检模型调用异常，转人工查验: {}", e.getMessage());
            return failResult(e.getMessage());
        }
    }

    private String buildPrompt(VisionQcRequest req, QcAiConfig tenantConfig) {
        String planBlock = buildPlanBlock(req);
        if (tenantConfig != null && StrUtil.isNotBlank(tenantConfig.getPromptTemplate())) {
            String tpl = tenantConfig.getPromptTemplate();
            String resolved = tpl.replace("{bundleNo}", StrUtil.blankToDefault(req.getBundleNo(), "-"))
                    .replace("{productName}", StrUtil.blankToDefault(req.getProductName(), "成衣"))
                    .replace("{planName}", StrUtil.blankToDefault(req.getPlanName(), "通用质检"));
            if (tpl.contains("{planItems}")) {
                return resolved.replace("{planItems}", planBlock);
            }
            // 自定义模板未写 {planItems} 占位符时，自动追加方案检测项，确保"按方案检查"始终生效
            if (StrUtil.isNotBlank(planBlock)) {
                resolved += "\n\n【本次质检方案检测项，必须逐项检查且不要检查方案之外的项目】\n"
                        + planBlock
                        + "\n判定规则：任一【致命缺陷/严重缺陷】检测项不合格即 REWORK；仅【轻微缺陷】可 PASS 并在 summary 说明。";
            }
            return resolved;
        }
        String head = "你是服装厂成衣终检专家。当前抽检扎号为 " + StrUtil.blankToDefault(req.getBundleNo(), "-")
                + "（款名：" + StrUtil.blankToDefault(req.getProductName(), "成衣") + "）。"
                + "质检方案：" + StrUtil.blankToDefault(req.getPlanName(), "通用质检") + "。\n";
        String checkRule = StrUtil.isNotBlank(planBlock)
                ? "请严格按以下质检方案检测项逐项检查照片（不要检查方案之外的项目）：\n" + planBlock + "\n"
                : "请根据现场拍摄的成衣与菲票照片，检查成衣外观平整度、线头修剪、污渍、色差及破损情况。\n";
        String tail = "逐项判定后给出总体结论，返回严格 JSON 格式（只输出 JSON，不要 markdown 标记、不要思考过程）："
                + "{\"result\":\"PASS或REWORK\",\"score\":0到100整数,\"summary\":\"不超过80字的简明中文质检评语\"}。"
                + "判定规则：任一【致命缺陷/严重缺陷】检测项不合格即 REWORK；仅【轻微缺陷】可 PASS 并在 summary 说明。";
        return head + checkRule + tail;
    }

    /** 把方案检测项拼成提示词片段；无方案检测项时返回空串 */
    private String buildPlanBlock(VisionQcRequest req) {
        List<String> items = req.getPlanItems();
        if (items == null || items.isEmpty()) {
            return "";
        }
        return String.join("\n", items);
    }

    private VisionQcResult parseModelReply(String reply, String modelName) {
        if (StrUtil.isBlank(reply)) {
            return failResult("模型返回空内容");
        }
        // 推理型模型常在 JSON 前后夹带 markdown 说明/思考过程，先剥离围栏再从中提取 JSON 对象
        String cleaned = stripMarkdownFence(reply);
        JSONObject obj = parseFirstJsonObject(cleaned);
        if (obj == null) {
            return failResult("模型结果解析失败: " + StrUtil.maxLength(cleaned, 120));
        }
        // 没返回 result 字段、或返回非法值时，一律不判定，转人工查验
        String res = obj.getStr("result");
        if (StrUtil.isBlank(res)) {
            return failResult("模型未返回判定结论");
        }
        res = res.trim().toUpperCase();
        if (!QcInspectResult.PASS.is(res) && !QcInspectResult.REWORK.is(res) && !QcInspectResult.SCRAP.is(res)) {
            return failResult("模型返回非法判定结论: " + StrUtil.maxLength(res, 40));
        }
        Integer score = obj.getInt("score");
        String summary = StrUtil.blankToDefault(obj.getStr("summary"), "AI视觉检测已完成");
        return VisionQcResult.builder()
                .providerCode(providerCode())
                .inspectResult(res)
                .score(score)
                .summary("[AI视觉质检·" + modelName + "] " + summary)
                .success(true)
                .build();
    }

    /** 去掉 markdown 代码围栏（```json ... ```），保留内部文本 */
    private String stripMarkdownFence(String reply) {
        String s = reply.trim();
        s = s.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        return s;
    }

    /**
     * 从可能夹带说明文字的文本中提取第一个合法 JSON 对象。
     * 先整体解析；失败则用大括号配对扫描，逐个尝试（跳过 markdown 标题/正文里的伪片段）。
     */
    private JSONObject parseFirstJsonObject(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        // 1) 整体就是 JSON
        try {
            return JSONUtil.parseObj(text);
        } catch (Exception ignored) {
            // 继续从文本中扫描
        }
        // 2) 大括号配对扫描，取含 result 字段的 JSON 对象
        for (String block : extractBraceBlocks(text)) {
            try {
                JSONObject obj = JSONUtil.parseObj(block);
                if (obj.containsKey("result")) {
                    return obj;
                }
            } catch (Exception ignored) {
                // 扫描下一个片段
            }
        }
        return null;
    }

    /** 按大括号配对提取所有 {...} 片段（兼容字符串值里的大括号） */
    private List<String> extractBraceBlocks(String text) {
        List<String> blocks = new ArrayList<>();
        int depth = 0;
        int start = -1;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                if (depth > 0) {
                    depth--;
                    if (depth == 0 && start >= 0) {
                        blocks.add(text.substring(start, i + 1));
                        start = -1;
                    }
                }
            }
        }
        return blocks;
    }

    /** 识别失败：不给出判定结论，由 Worker 标记待人工查验，严禁自动放行 */
    private VisionQcResult failResult(String reason) {
        return VisionQcResult.builder()
                .providerCode(providerCode())
                .inspectResult(null)
                .score(null)
                .summary("[AI视觉质检·待人工查验] 照片已留存（原因: " + StrUtil.maxLength(reason, 80) + "）")
                .success(false)
                .build();
    }
}
