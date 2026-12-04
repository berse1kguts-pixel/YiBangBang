package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 金蝶生产任务单同步结果
 */
@Data
@Builder
public class MoTaskSyncResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** FULL-全量 INCREMENTAL-增量 */
    private String mode;

    /** 任务单数量 */
    private int taskCount;

    /** 商品行数量 */
    private int itemCount;

    /** 失败数量 */
    private int failCount;

    /** 金蝶已删除标记数量 */
    private int deletedCount;

    private long costMs;

    private LocalDateTime syncTime;
}
