package com.ybb.mes.tenant.message.model.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class MessageQueryReq implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long page = 1L;

    private Long size = 10L;

    /**
     * 是否只查未读：true-仅未读，false/null-全部
     */
    private Boolean unreadOnly;

    /**
     * 业务类型过滤 (可选，如 TEAM_PLAN, QC_RECORD 等)
     */
    private String bizType;
}
