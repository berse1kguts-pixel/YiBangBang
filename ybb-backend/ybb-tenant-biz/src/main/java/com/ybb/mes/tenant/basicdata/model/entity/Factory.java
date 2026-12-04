package com.ybb.mes.tenant.basicdata.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 外协加工厂档案 (md_factory)
 */
@Data
@TableName("md_factory")
public class Factory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 工厂编码（如 FAC_001） */
    private String factoryCode;

    /** 工厂名称 */
    private String factoryName;

    /** 联系人 */
    private String contactPerson;

    /** 联系电话 */
    private String contactPhone;

    /** 地址 */
    private String address;

    /** 可承接工序ID串（逗号分隔） */
    private String processCaps;

    /** 可承接工序名称快照 */
    private String processCapsName;

    /** 结算方式：PIECE / PROCESS / MONTH */
    private String settleType;

    /** 状态：ENABLED / DISABLED */
    private String status;

    private String remark;

    private Integer isDeleted;

    private String createdBy;

    private LocalDateTime createdTime;

    private String updatedBy;

    private LocalDateTime updatedTime;
}
