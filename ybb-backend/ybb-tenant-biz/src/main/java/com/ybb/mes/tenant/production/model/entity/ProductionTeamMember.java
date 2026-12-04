package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 班组成员
 */
@Data
@TableName("production_team_member")
public class ProductionTeamMember implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long teamId;

    private Long userId;

    /** 成员姓名快照 */
    private String userName;

    /** 账号快照 */
    @TableField("username")
    private String loginAccount;

    /** 部门快照 */
    private String deptName;

    /** 手机号快照 */
    private String phone;

    /** 是否班组长：1-是 0-否 */
    private Integer isLeader;

    private LocalDateTime createdTime;
}
