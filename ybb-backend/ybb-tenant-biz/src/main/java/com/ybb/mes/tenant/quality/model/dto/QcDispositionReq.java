package com.ybb.mes.tenant.quality.model.dto;

import lombok.Data;

/**
 * 返修处置请求
 */
@Data
public class QcDispositionReq {

    /** 处理意见/返修要求 */
    private String disposition;

    /** PASS / REWORK / SCRAP / PENDING */
    private String inspectResult;

    /** 可选：批量更新不良明细的返工状态 NONE / PENDING / RESOLVED */
    private String reworkStatus;

    /** 可选：人工判定后回写 AI 状态（如 MANUAL 表示已人工判定），不传则保持原值 */
    private String aiStatus;
}
