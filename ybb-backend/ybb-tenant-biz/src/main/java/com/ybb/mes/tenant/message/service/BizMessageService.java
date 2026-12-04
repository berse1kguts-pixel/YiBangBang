package com.ybb.mes.tenant.message.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.model.dto.MessageQueryReq;
import com.ybb.mes.tenant.message.model.dto.MessageTarget;
import com.ybb.mes.tenant.message.model.vo.UserMessageVO;

import java.util.List;

/**
 * 业务消息分发与查收核心服务
 */
public interface BizMessageService {

    /**
     * 投递业务流转消息
     *
     * @param message 消息内容
     * @param target  接收目标（班组、组长、个人或指定角色）
     */
    void dispatch(BizMessageDTO message, MessageTarget target);

    /**
     * 按角色编码投递业务消息（自动匹配当前租户下拥有该角色的活跃人员）
     *
     * @param roleCode 角色编码 (如 ROLE_WAREHOUSE / ROLE_PLANNER / ROLE_QC / ROLE_MANAGER)
     * @param message  消息内容
     */
    void sendByRole(String roleCode, BizMessageDTO message);

    /**
     * 按角色编码及展示名称投递业务消息
     */
    void sendByRole(String roleCode, String roleName, BizMessageDTO message);

    /**
     * 按多个角色批量投递业务消息
     *
     * @param roleCodes 角色编码集合
     * @param message   消息内容
     */
    void sendByRoles(List<String> roleCodes, BizMessageDTO message);

    /**
     * 按班组全员投递业务消息（班组长 + 班组成员）
     */
    void sendByTeam(Long teamId, String teamName, BizMessageDTO message);

    /**
     * 仅向班组长投递业务消息
     */
    void sendByTeamLeader(Long teamId, String teamName, BizMessageDTO message);

    /**
     * 按指定个人精准投递业务消息
     */
    void sendByUser(Long userId, String userName, BizMessageDTO message);

    /**
     * 根据角色编码查询当前租户下该角色的所有关联人员
     *
     * @param tenantId 租户ID
     * @param roleCode 角色编码 (如 RoleConstants.WAREHOUSE, RoleConstants.PLANNER 等)
     * @return 匹配的用户列表
     */
    List<com.ybb.mes.common.system.entity.SysUser> getUsersByRole(String tenantId, String roleCode);

    /**
     * 分页查询当前登录人的业务消息列表
     */
    PageResult<UserMessageVO> listMyMessages(MessageQueryReq req);

    /**
     * 查询当前登录人的未读消息总数
     */
    Long countMyUnread();

    /**
     * 标记消息为已读
     *
     * @param recipientIds 查收明细主键列表
     */
    void markAsRead(List<Long> recipientIds);

    /**
     * 全部标记为已读
     */
    void markAllAsRead();
}
