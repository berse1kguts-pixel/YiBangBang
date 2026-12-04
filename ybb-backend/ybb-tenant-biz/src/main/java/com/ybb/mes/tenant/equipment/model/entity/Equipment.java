package com.ybb.mes.tenant.equipment.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 设备台账
 */
@Data
@TableName("equipment")
public class Equipment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 设备编号，如 SEW-001 */
    private String eqCode;

    /** 设备名称，如 电脑平缝机 */
    private String eqName;

    /** 设备类型：SEWING-缝制 CUTTING-裁剪 IRONING-整烫 PACKING-包装 QUALITY-质检 OTHER-其他 */
    private String eqType;

    private String model;

    private String brand;

    /** 所属车间 */
    private String workshop;

    /** 安装位置 */
    private String location;

    /** 责任人 */
    private String keeper;

    private String supplier;

    private LocalDate purchaseDate;

    private LocalDate enabledDate;

    /** 状态：NORMAL-正常 MAINT-维保中 FAULT-故障 SCRAP-报废 */
    private String status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
