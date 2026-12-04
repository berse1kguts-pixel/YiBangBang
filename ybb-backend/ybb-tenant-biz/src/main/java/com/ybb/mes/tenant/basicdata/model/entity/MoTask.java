package com.ybb.mes.tenant.basicdata.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 金蝶生产任务单快照 (mo_task)
 */
@Data
@TableName("mo_task")
public class MoTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 金蝶任务单内码ID */
    private String kdId;

    /** 任务单号 */
    private String billNo;

    /** 关联金蝶销售订单号 */
    private String saleOrderNo;

    /** 关联金蝶销售订单内码ID */
    private String saleOrderKdId;

    /** 单据日期 */
    private LocalDate billDate;

    /** 计划开工日期 */
    private LocalDate planStartDate;

    /** 计划完工日期 */
    private LocalDate planEndDate;

    /** 单据状态：A-新增 Z-未审核 C-已审核 */
    private String billStatus;

    /** 完工状态：C-未完工 S-已完工 H-手动完工 */
    private String billCloseState;

    /** 生产车间ID */
    private String deptId;

    /** 生产车间名称 */
    private String deptName;

    /** 计划员ID */
    private String plannerId;

    /** 计划员名称 */
    private String plannerName;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 审核人名称 */
    private String auditorName;

    /** 领料状态 */
    private String pickStatus;

    /** 入库执行状态 */
    private String ioStatus;

    /** 入库状态：A-未入库 Z-部分入库 C-完全入库 */
    private String realIoStatus;

    /** 接受状态：PENDING-待接受 ACCEPTED-已接受 REJECTED-已拒绝 CLOSED-已关闭 */
    private String acceptStatus;

    private String acceptedBy;

    private LocalDateTime acceptedTime;

    private String rejectReason;

    private String closedBy;

    private LocalDateTime closedTime;

    private String closeReason;

    /** 金蝶自定义字段 JSON */
    private String customField;

    private String remark;

    /** 金蝶端更新时间 */
    private LocalDateTime kdModifyTime;

    /** 同步快照时间 */
    private LocalDateTime syncTime;

    /** 金蝶是否已删除：1-已删除 0-正常 */
    private Integer kdDeleted;
}
