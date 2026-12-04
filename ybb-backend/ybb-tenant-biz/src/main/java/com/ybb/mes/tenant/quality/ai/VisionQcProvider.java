package com.ybb.mes.tenant.quality.ai;

/**
 * 视觉质检 AI 模型 Provider 抽象接口（支持多大模型/识图服务可插拔扩展）
 */
public interface VisionQcProvider {

    /**
     * Provider 唯一编码（如 mock / openai-compatible / qwen-vl / doubao-vl）
     */
    String providerCode();

    /**
     * 执行成衣视觉质检与菲票识图分析
     */
    VisionQcResult analyze(VisionQcRequest request);
}
