package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 排产单追加备注（ps_schedule_remark），只追加不修改
 */
@Data
@TableName("ps_schedule_remark")
public class PsScheduleRemark implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 关联 ps_schedule.id */
    private Long scheduleId;

    /** 排产单号快照 */
    private String scheduleNo;

    /** 备注内容 */
    private String content;

    /** 备注人 */
    private String remarkBy;

    /** 备注时间 */
    private LocalDateTime remarkTime;

    private LocalDateTime createdTime;
}
