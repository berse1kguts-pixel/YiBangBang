package com.ybb.mes.common.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户用户
 */
@Data
@TableName("sys_user")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private String username;

    private String password;

    private String realName;

    private String phone;

    private String email;

    /** 头像（base64 data URL） */
    private String avatar;

    private Long deptId;

    /**
     * 移动端工位视角（固定属性）：WORKER 加工工人 / QC 质检工人 / LEADER 组长 / MANAGER 车间主任 / BOSS 老板
     * 决定工位端登录后看到的界面
     */
    private String mobileView;

    /** 1-租户超管 0-普通用户 */
    private Integer isAdmin;

    /** 1-正常 0-停用 */
    private Integer status;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
