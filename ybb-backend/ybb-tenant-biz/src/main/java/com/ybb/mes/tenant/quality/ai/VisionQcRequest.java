package com.ybb.mes.tenant.quality.ai;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 视觉质检模型请求上下文
 */
@Data
@Builder
public class VisionQcRequest {
    private String tenantId;
    private String recordNo;
    private String bundleNo;
    private String productNumber;
    private String productName;
    private String inspectStage;

    /** 关联的质检方案ID（AI 快检按方案检测项判定） */
    private Long planId;

    /** 关联的质检方案名称 */
    private String planName;

    /**
     * 质检方案检测项摘要（由 worker 从 md_qc_plan_item 加载并格式化）。
     * 每项形如："1. 线头修剪[严重/目测] 判定标准: 单件不超过2处"。
     * 用字符串解耦 ai 包与 quality entity，模型提示词据此逐项判定。
     */
    private List<String> planItems;

    private List<String> photoUrls;
}
