package com.ybb.mes.tenant.message.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.constant.RoleConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.tenant.message.mapper.SysBizMessageMapper;
import com.ybb.mes.tenant.message.mapper.SysBizMessageRecipientMapper;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.model.dto.MessageQueryReq;
import com.ybb.mes.tenant.message.model.dto.MessageTarget;
import com.ybb.mes.tenant.message.model.entity.SysBizMessage;
import com.ybb.mes.tenant.message.model.entity.SysBizMessageRecipient;
import com.ybb.mes.tenant.message.model.vo.UserMessageVO;
import com.ybb.mes.tenant.message.service.BizMessageService;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMemberMapper;
import com.ybb.mes.tenant.production.model.entity.ProductionTeam;
import com.ybb.mes.tenant.production.model.entity.ProductionTeamMember;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BizMessageServiceImpl implements BizMessageService {

    private final SysBizMessageMapper messageMapper;
    private final SysBizMessageRecipientMapper recipientMapper;
    private final ProductionTeamMapper teamMapper;
    private final ProductionTeamMemberMapper teamMemberMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dispatch(BizMessageDTO message, MessageTarget target) {
        if (message == null || StrUtil.isBlank(message.getTitle())) {
            throw new BizException("消息标题不能为空");
        }
        if (target == null || target.getTargetType() == null) {
            throw new BizException("消息接收对象必须设置");
        }
        if (MessageTarget.TargetType.ROLE.equals(target.getTargetType())) {
            if (StrUtil.isBlank(target.getTargetRoleCode())) {
                throw new BizException("角色通知必须指定角色编码");
            }
        } else {
            if (target.getTargetId() == null) {
                throw new BizException("消息接收目标ID必须设置");
            }
        }

        LoginUser loginUser = AuthContext.get();
        String tenantId = loginUser != null ? loginUser.getTenantId()
                : (StrUtil.isNotBlank(message.getTenantId()) ? message.getTenantId() : "default");
        Long senderId = loginUser != null ? loginUser.getUserId() : 0L;
        String senderName = loginUser != null ? (StrUtil.isNotBlank(loginUser.getRealName()) ? loginUser.getRealName() : loginUser.getUsername()) : "系统/金蝶";

        LocalDateTime now = LocalDateTime.now();

        // 1. 消息主表记录入库
        SysBizMessage entity = SysBizMessage.builder()
                .tenantId(tenantId)
                .bizType(message.getBizType())
                .bizId(message.getBizId())
                .title(message.getTitle())
                .content(message.getContent())
                .targetType(target.getTargetType().name())
                .targetId(target.getTargetId() != null ? target.getTargetId() : 0L)
                .targetName(StrUtil.isNotBlank(target.getTargetName()) ? target.getTargetName() : target.getTargetRoleCode())
                .routePath(message.getRoutePath())
                .senderId(senderId)
                .senderName(senderName)
                .createdTime(now)
                .build();
        messageMapper.insert(entity);

        // 2. 解析接收人用户ID集合
        Set<Long> recipientUserIds = new LinkedHashSet<>();
        if (MessageTarget.TargetType.USER.equals(target.getTargetType())) {
            if (target.getTargetId() != null) {
                recipientUserIds.add(target.getTargetId());
            }
        } else if (MessageTarget.TargetType.TEAM.equals(target.getTargetType())) {
            Long teamId = target.getTargetId();
            if (teamId != null) {
                // 查询该班组的所有成员
                List<ProductionTeamMember> members = teamMemberMapper.selectList(Wrappers.<ProductionTeamMember>lambdaQuery()
                        .eq(ProductionTeamMember::getTenantId, tenantId)
                        .eq(ProductionTeamMember::getTeamId, teamId));
                for (ProductionTeamMember m : members) {
                    if (m.getUserId() != null) {
                        recipientUserIds.add(m.getUserId());
                    }
                }
                // 查询班组长
                ProductionTeam team = teamMapper.selectById(teamId);
                if (team != null && team.getLeaderId() != null) {
                    recipientUserIds.add(team.getLeaderId());
                }
            }
        } else if (MessageTarget.TargetType.TEAM_LEADER.equals(target.getTargetType())) {
            Long teamId = target.getTargetId();
            if (teamId != null) {
                ProductionTeam team = teamMapper.selectById(teamId);
                if (team != null && team.getLeaderId() != null) {
                    recipientUserIds.add(team.getLeaderId());
                }
            }
        } else if (MessageTarget.TargetType.ROLE.equals(target.getTargetType())) {
            String roleCode = target.getTargetRoleCode();
            List<SysUser> roleUsers = getUsersByRole(tenantId, roleCode);
            for (SysUser u : roleUsers) {
                if (u.getId() != null) {
                    recipientUserIds.add(u.getId());
                }
            }
        }

        if (recipientUserIds.isEmpty()) {
            log.warn("[BizMessage] 消息已保存，但未匹配到有效接收用户: target={}", target);
            return;
        }

        // 3. 批量生成查收记录
        for (Long uid : recipientUserIds) {
            SysBizMessageRecipient recipient = SysBizMessageRecipient.builder()
                    .tenantId(tenantId)
                    .messageId(entity.getId())
                    .userId(uid)
                    .isRead(0)
                    .createdTime(now)
                    .build();
            recipientMapper.insert(recipient);
        }
        log.info("[BizMessage] 消息投递成功: msgId={}, bizType={}, target={}, 接收人数={}",
                entity.getId(), entity.getBizType(), target, recipientUserIds.size());
    }

    @Override
    public PageResult<UserMessageVO> listMyMessages(MessageQueryReq req) {
        String tenantId = AuthContext.tenantId();
        Long userId = AuthContext.require().getUserId();

        long pageNum = req != null && req.getPage() != null ? req.getPage() : 1L;
        long pageSize = req != null && req.getSize() != null ? req.getSize() : 10L;

        LambdaQueryWrapper<SysBizMessageRecipient> wrapper = Wrappers.<SysBizMessageRecipient>lambdaQuery()
                .eq(SysBizMessageRecipient::getTenantId, tenantId)
                .eq(SysBizMessageRecipient::getUserId, userId);

        if (req != null && Boolean.TRUE.equals(req.getUnreadOnly())) {
            wrapper.eq(SysBizMessageRecipient::getIsRead, 0);
        }

        // 精确类型过滤：关联消息主表对应的 ID 集合，保证分页与总数严格一致
        if (req != null && StrUtil.isNotBlank(req.getBizType())) {
            List<Long> matchedMsgIds = messageMapper.selectList(Wrappers.<SysBizMessage>lambdaQuery()
                    .eq(SysBizMessage::getTenantId, tenantId)
                    .eq(SysBizMessage::getBizType, req.getBizType().trim())
                    .select(SysBizMessage::getId))
                    .stream().map(SysBizMessage::getId).toList();
            if (matchedMsgIds.isEmpty()) {
                return PageResult.of(Collections.emptyList(), 0L, pageNum, pageSize);
            }
            wrapper.in(SysBizMessageRecipient::getMessageId, matchedMsgIds);
        }

        wrapper.orderByAsc(SysBizMessageRecipient::getIsRead)
                .orderByDesc(SysBizMessageRecipient::getCreatedTime);

        IPage<SysBizMessageRecipient> page = recipientMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<SysBizMessageRecipient> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(Collections.emptyList(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        Set<Long> messageIds = records.stream().map(SysBizMessageRecipient::getMessageId).collect(Collectors.toSet());
        Map<Long, SysBizMessage> messageMap = messageMapper.selectBatchIds(messageIds).stream()
                .collect(Collectors.toMap(SysBizMessage::getId, m -> m, (a, b) -> a));

        List<UserMessageVO> voList = new ArrayList<>();
        for (SysBizMessageRecipient r : records) {
            SysBizMessage msg = messageMap.get(r.getMessageId());
            if (msg == null) {
                continue;
            }
            if (req != null && StrUtil.isNotBlank(req.getBizType()) && !req.getBizType().equalsIgnoreCase(msg.getBizType())) {
                continue;
            }
            UserMessageVO vo = UserMessageVO.builder()
                    .id(r.getId())
                    .messageId(msg.getId())
                    .bizType(msg.getBizType())
                    .bizId(msg.getBizId())
                    .title(msg.getTitle())
                    .content(msg.getContent())
                    .targetType(msg.getTargetType())
                    .targetName(msg.getTargetName())
                    .routePath(msg.getRoutePath())
                    .senderName(msg.getSenderName())
                    .isRead(r.getIsRead())
                    .readTime(r.getReadTime())
                    .createdTime(r.getCreatedTime())
                    .build();
            voList.add(vo);
        }

        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Long countMyUnread() {
        String tenantId = AuthContext.tenantId();
        Long userId = AuthContext.require().getUserId();
        return recipientMapper.selectCount(Wrappers.<SysBizMessageRecipient>lambdaQuery()
                .eq(SysBizMessageRecipient::getTenantId, tenantId)
                .eq(SysBizMessageRecipient::getUserId, userId)
                .eq(SysBizMessageRecipient::getIsRead, 0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(List<Long> recipientIds) {
        if (CollUtil.isEmpty(recipientIds)) {
            return;
        }
        String tenantId = AuthContext.tenantId();
        Long userId = AuthContext.require().getUserId();
        LocalDateTime now = LocalDateTime.now();

        for (Long id : recipientIds) {
            recipientMapper.update(null, Wrappers.<SysBizMessageRecipient>lambdaUpdate()
                    .set(SysBizMessageRecipient::getIsRead, 1)
                    .set(SysBizMessageRecipient::getReadTime, now)
                    .eq(SysBizMessageRecipient::getId, id)
                    .eq(SysBizMessageRecipient::getTenantId, tenantId)
                    .eq(SysBizMessageRecipient::getUserId, userId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllAsRead() {
        String tenantId = AuthContext.tenantId();
        Long userId = AuthContext.require().getUserId();
        LocalDateTime now = LocalDateTime.now();

        recipientMapper.update(null, Wrappers.<SysBizMessageRecipient>lambdaUpdate()
                .set(SysBizMessageRecipient::getIsRead, 1)
                .set(SysBizMessageRecipient::getReadTime, now)
                .eq(SysBizMessageRecipient::getTenantId, tenantId)
                .eq(SysBizMessageRecipient::getUserId, userId)
                .eq(SysBizMessageRecipient::getIsRead, 0));
    }

    @Override
    public void sendByRole(String roleCode, BizMessageDTO message) {
        sendByRole(roleCode, roleCode, message);
    }

    @Override
    public void sendByRole(String roleCode, String roleName, BizMessageDTO message) {
        dispatch(message, MessageTarget.toRole(roleCode, roleName));
    }

    @Override
    public void sendByRoles(List<String> roleCodes, BizMessageDTO message) {
        if (CollUtil.isEmpty(roleCodes)) {
            return;
        }
        for (String roleCode : roleCodes) {
            if (StrUtil.isNotBlank(roleCode)) {
                sendByRole(roleCode.trim(), message);
            }
        }
    }

    @Override
    public void sendByTeam(Long teamId, String teamName, BizMessageDTO message) {
        dispatch(message, MessageTarget.toTeam(teamId, teamName));
    }

    @Override
    public void sendByTeamLeader(Long teamId, String teamName, BizMessageDTO message) {
        dispatch(message, MessageTarget.toTeamLeader(teamId, teamName));
    }

    @Override
    public void sendByUser(Long userId, String userName, BizMessageDTO message) {
        dispatch(message, MessageTarget.toUser(userId, userName));
    }

    @Override
    public List<SysUser> getUsersByRole(String tenantId, String roleCode) {
        if (StrUtil.isBlank(tenantId) || StrUtil.isBlank(roleCode)) {
            return Collections.emptyList();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        // 1) 优先按标准角色编码或角色名称模糊查 sys_role + sys_user_role
        boolean isMerchandiser = RoleConstants.MERCHANDISER.equalsIgnoreCase(roleCode)
                || StrUtil.containsIgnoreCase(roleCode, "MERCHANDISER")
                || StrUtil.containsIgnoreCase(roleCode, "跟单");
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getTenantId, tenantId)
                .and(q -> q.eq(SysRole::getRoleCode, roleCode)
                        .or().like(SysRole::getRoleCode, roleCode)
                        .or().like(SysRole::getRoleName, roleCode)
                        .or(isMerchandiser, sub -> sub.like(SysRole::getRoleName, "跟单"))));
        if (CollUtil.isNotEmpty(roles)) {
            List<Long> roleIds = roles.stream().map(SysRole::getId).toList();
            List<SysUserRole> userRoles = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                    .eq(SysUserRole::getTenantId, tenantId)
                    .in(SysUserRole::getRoleId, roleIds));
            for (SysUserRole ur : userRoles) {
                if (ur.getUserId() != null) {
                    userIds.add(ur.getUserId());
                }
            }
        }

        // 2) 若对应 mobileView（如 QC / MANAGER / BOSS / LEADER），联动查找拥有该视角的员工
        String cleanCode = StrUtil.removePrefixIgnoreCase(roleCode, RoleConstants.PREFIX).toUpperCase();
        List<SysUser> viewUsers = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getStatus, 1)
                .eq(SysUser::getMobileView, cleanCode));
        for (SysUser u : viewUsers) {
            userIds.add(u.getId());
        }

        // 3) 若目标是管理类角色但企业未配置具体人，安全兜底通知企业管理员，防止消息断流
        if (userIds.isEmpty()) {
            return userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getTenantId, tenantId)
                    .eq(SysUser::getStatus, 1)
                    .eq(SysUser::getIsAdmin, 1));
        }

        return userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getStatus, 1)
                .in(SysUser::getId, userIds));
    }
}
