package com.ybb.mes.common.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 平台端用户
 */
@Data
@TableName("sys_platform_user")
public class SysPlatformUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String realName;

    private String phone;

    /** 1-正常 0-停用 */
    private Integer status;

    /** 1-超级管理员 0-普通 */
    private Integer isSuper;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
