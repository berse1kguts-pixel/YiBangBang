package com.ybb.mes.tenant.equipment.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备巡检记录
 */
@Data
@TableName("equipment_inspection")
public class EquipmentInspection implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 巡检单号，如 XJ20261113001 */
    private String inspectionNo;

    private Long equipmentId;

    /** 设备编码快照 */
    private String eqCode;

    /** 设备名称快照 */
    private String eqName;

    /** 巡检类型：DAILY-日常 WEEKLY-周检 MONTHLY-月检 SPECIAL-专项 */
    private String inspectType;

    private String inspector;

    private LocalDateTime inspectTime;

    /** 巡检结果：NORMAL-正常 ABNORMAL-异常 */
    private String result;

    private String problemDesc;

    /** 处理状态：PENDING-待处理 DONE-已处理，正常记录为空 */
    private String handleStatus;

    private String handler;

    private LocalDateTime handleTime;

    private String handleRemark;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
