package com.ybb.mes.common.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统租户
 */
@Data
@TableName("sys_tenant")
public class SysTenant implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户编号（登录时输入） */
    private String tenantId;

    private String tenantName;

    /** 企业 LOGO（base64 data URL） */
    private String logo;

    private String contactName;

    private String contactPhone;

    private String email;

    private String address;

    private String intro;

    /** 1-正常 0-停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
