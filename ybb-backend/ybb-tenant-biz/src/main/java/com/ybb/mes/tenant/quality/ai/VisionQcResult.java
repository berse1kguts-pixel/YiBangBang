package com.ybb.mes.tenant.quality.ai;

import lombok.Builder;
import lombok.Data;

/**
 * 视觉质检模型分析结果
 */
@Data
@Builder
public class VisionQcResult {
    /** 实际执行的 Provider 标识 */
    private String providerCode;
    /** 检验判定结论：PASS / REWORK / SCRAP */
    private String inspectResult;
    /** 视觉综合评分 (0-100) */
    private Integer score;
    /** AI 质检分析评语 */
    private String summary;
    /** 本次是否成功完成识别 */
    private boolean success;
}
