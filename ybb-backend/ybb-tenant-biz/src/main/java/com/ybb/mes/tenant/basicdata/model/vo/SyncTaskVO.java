package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 同步任务配置与最近执行状态
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncTaskVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String taskCode;

    private String taskName;

    private String syncType;

    private String description;

    /** 每日执行时间 HH:mm */
    private String scheduleTime;

    /** FULL-全量 / INCREMENTAL-增量 */
    private String syncMode;

    private Integer enabled;

    private Integer runOnStartup;

    private LocalDateTime lastRunTime;

    private String lastRunStatus;

    private String lastRunMode;

    private Long lastRunCostMs;

    private String lastRunMessage;

    private String lastTriggerType;

    /** 下次计划执行时间（停用时为空） */
    private LocalDateTime nextRunTime;

    /** 是否正在执行 */
    private Boolean running;
}
