package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 发扎结果
 */
@Data
public class SewIssueVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成功发扎数量 */
    private int issuedCount;

    /** 跳过的数量（非待发扎状态） */
    private int skippedCount;
}
