package com.ybb.mes.tenant.production.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生产班组
 */
@Data
@TableName("production_team")
public class ProductionTeam implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 班组编码 */
    private String teamCode;

    /** 班组名称 */
    private String teamName;

    /** 所属车间 */
    private String workshop;

    /** 班组职责编码，逗号分隔 */
    private String processCodes;

    /** 班组长用户ID */
    private Long leaderId;

    /** 班组长姓名快照 */
    private String leaderName;

    /** ENABLED-启用 DISABLED-停用 */
    private String status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
