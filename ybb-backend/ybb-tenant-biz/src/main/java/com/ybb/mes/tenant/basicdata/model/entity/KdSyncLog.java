package com.ybb.mes.tenant.basicdata.model.entity;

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
 * 金蝶同步执行日志实体 (kd_sync_log)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("kd_sync_log")
public class KdSyncLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 同步对象: MATERIAL, UNIT, STORE, BOM, MO_TASK */
    private String syncType;

    /** 触发类型: AUTO-定时, MANUAL-手动, RETRY-单条重试 */
    private String triggerType;

    /** 同步模式: FULL-全量, INCREMENT-增量 */
    private String syncMode;

    /** 对应单据/记录金蝶ID或编码 */
    private String bizId;

    /** 执行结果: SUCCESS, FAILED, PARTIAL */
    private String status;

    private Integer totalCount;
    private Integer successCount;
    private Integer failCount;

    private String requestParams;
    private String responseSummary;

    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long costMs;
}
