package com.ybb.mes.common.sync.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 金蝶同步任务配置实体 (sys_sync_task)
 *
 * <p>每个租户可独立配置任务的每日执行时间、同步模式与启停状态，
 * 执行结果回写到任务行，执行明细记录在 kd_sync_log。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_sync_task")
public class SysSyncTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 任务编码：MATERIAL_SYNC / BOM_SYNC */
    private String taskCode;

    private String taskName;

    /** 同步对象类型：MATERIAL / BOM */
    private String syncType;

    private String description;

    /** 每日执行时间 HH:mm */
    private String scheduleTime;

    /** 同步模式：FULL-全量 / INCREMENTAL-增量 */
    private String syncMode;

    /** 是否启用：1-启用 0-停用 */
    private Integer enabled;

    /** 启动时执行：1-是 0-否 */
    private Integer runOnStartup;

    private LocalDateTime lastRunTime;

    /** RUNNING / SUCCESS / PARTIAL / FAILED */
    private String lastRunStatus;

    private String lastRunMode;

    private Long lastRunCostMs;

    private String lastRunMessage;

    /** AUTO / MANUAL / TASK / STARTUP */
    private String lastTriggerType;

    private Integer sortNo;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
