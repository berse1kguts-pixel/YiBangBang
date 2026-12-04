package com.ybb.mes.tenant.equipment.hanger.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 数采推送应答
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HangerPushResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否确认成功 */
    private boolean ackSuccess;

    /** 批次号回传 */
    private String batchId;

    /** 本批次上报总数 */
    private int totalReceived;

    /** 实际插入/更新入库条数 */
    private int upsertCount;

    /** 提示消息 */
    private String message;
}
