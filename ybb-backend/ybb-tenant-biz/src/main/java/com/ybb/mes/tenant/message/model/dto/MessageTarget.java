package com.ybb.mes.tenant.message.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 消息接收对象设置
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageTarget implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 接收对象类型
     */
    private TargetType targetType;

    /**
     * 目标ID (班组ID 或 用户ID 或 角色ID)
     */
    private Long targetId;

    /**
     * 目标角色编码 (当 targetType=ROLE 时生效，如 ROLE_WAREHOUSE / ROLE_PLANNER / ROLE_QC)
     */
    private String targetRoleCode;

    /**
     * 目标名称快照 (如 "裁剪一组" / "张三" / "配料仓管")
     */
    private String targetName;

    public enum TargetType {
        TEAM, TEAM_LEADER, USER, ROLE
    }

    public static MessageTarget toRole(String roleCode, String roleName) {
        return MessageTarget.builder()
                .targetType(TargetType.ROLE)
                .targetRoleCode(roleCode)
                .targetName(roleName)
                .build();
    }

    public static MessageTarget toRole(String roleCode) {
        return toRole(roleCode, roleCode);
    }

    public static MessageTarget toTeam(Long teamId, String teamName) {
        return MessageTarget.builder()
                .targetType(TargetType.TEAM)
                .targetId(teamId)
                .targetName(teamName)
                .build();
    }

    public static MessageTarget toTeamLeader(Long teamId, String teamName) {
        return MessageTarget.builder()
                .targetType(TargetType.TEAM_LEADER)
                .targetId(teamId)
                .targetName(teamName)
                .build();
    }

    public static MessageTarget toUser(Long userId, String userName) {
        return MessageTarget.builder()
                .targetType(TargetType.USER)
                .targetId(userId)
                .targetName(userName)
                .build();
    }
}
