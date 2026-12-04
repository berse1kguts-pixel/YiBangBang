package com.ybb.mes.tenant.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.JwtTokenUtil;
import com.ybb.mes.common.auth.LoginResult;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.auth.UserType;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysTenant;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysTenantMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.common.util.PasswordUtil;
import com.ybb.mes.tenant.system.model.dto.TenantLoginReq;
import com.ybb.mes.tenant.system.service.TenantAuthService;
import com.ybb.mes.tenant.system.service.TenantMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantAuthServiceImpl implements TenantAuthService {

    private final SysTenantMapper tenantMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final TenantMenuService tenantMenuService;
    private final JwtTokenUtil jwtTokenUtil;

    @Override
    public LoginResult login(TenantLoginReq req) {
        SysTenant tenant = tenantMapper.selectOne(Wrappers.<SysTenant>lambdaQuery()
                .eq(SysTenant::getTenantId, req.getTenantId()));
        if (tenant == null) {
            throw new BizException("租户不存在，请确认租户编号");
        }
        if (tenant.getStatus() == null || tenant.getStatus() != 1) {
            throw new BizException("租户已停用，请联系平台管理员");
        }

        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, req.getTenantId())
                .eq(SysUser::getUsername, req.getUsername()));
        if (user == null || !PasswordUtil.matches(req.getPassword(), user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException("账号已停用，请联系企业管理员");
        }

        LoginUser loginUser = buildLoginUser(user, tenant);
        List<String> roleCodes = loadRoleCodes(user.getId(), user.getTenantId());
        return LoginResult.builder()
                .token(jwtTokenUtil.create(loginUser))
                .userType(UserType.TENANT)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .tenantId(tenant.getTenantId())
                .tenantName(tenant.getTenantName())
                .avatar(user.getAvatar())
                .admin(loginUser.isAdmin())
                .menus(tenantMenuService.myMenus(loginUser))
                .roleCodes(roleCodes)
                .mobileView(resolveEffectiveMobileView(user, roleCodes))
                .build();
    }

    @Override
    public LoginResult profile() {
        LoginUser current = AuthContext.require();
        SysUser user = userMapper.selectById(current.getUserId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        SysTenant tenant = tenantMapper.selectOne(Wrappers.<SysTenant>lambdaQuery()
                .eq(SysTenant::getTenantId, user.getTenantId()));
        if (tenant == null || tenant.getStatus() == null || tenant.getStatus() != 1) {
            throw new BizException(401, "租户已停用，请联系平台管理员");
        }

        LoginUser loginUser = buildLoginUser(user, tenant);
        List<String> roleCodes = loadRoleCodes(user.getId(), user.getTenantId());
        return LoginResult.builder()
                .userType(UserType.TENANT)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .tenantId(tenant.getTenantId())
                .tenantName(tenant.getTenantName())
                .avatar(user.getAvatar())
                .admin(loginUser.isAdmin())
                .menus(tenantMenuService.myMenus(loginUser))
                .roleCodes(roleCodes)
                .mobileView(resolveEffectiveMobileView(user, roleCodes))
                .build();
    }

    @Override
    public void updateAvatar(String avatar) {
        LoginUser current = AuthContext.require();
        SysUser user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setAvatar(avatar);
        userMapper.updateById(user);
    }

    private LoginUser buildLoginUser(SysUser user, SysTenant tenant) {
        return LoginUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .userType(UserType.TENANT)
                .tenantId(tenant.getTenantId())
                .tenantName(tenant.getTenantName())
                .admin(user.getIsAdmin() != null && user.getIsAdmin() == 1)
                .build();
    }

    /**
     * 查询用户角色编码，用于字段级可见性控制
     * （如计件工价仅技术科 / IE / 管理层可见，一线员工不展示金额）
     */
    private List<String> loadRoleCodes(Long userId, String tenantId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<SysUserRole> relations = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getUserId, userId)
                .eq(SysUserRole::getTenantId, tenantId));
        if (relations == null || relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> roleIds = relations.stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }
        return roles.stream()
                .filter(r -> r.getStatus() == null || r.getStatus() == 1)
                .map(SysRole::getRoleCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());
    }

    /**
     * 解析移动端有效工位视角：
     * 优先使用显式设置的非默认视角；若为空或误置为 WORKER，则按角色编码自动推导兜底
     * （例如 QC_INSPECTOR -> QC，避免质检员误进普通生产报工页）。
     */
    private String resolveEffectiveMobileView(SysUser user, List<String> roleCodes) {
        String configured = user.getMobileView() == null ? "" : user.getMobileView().trim().toUpperCase();
        if (StrUtil.isNotBlank(configured) && !"WORKER".equals(configured)) {
            return configured;
        }
        if (user.getIsAdmin() != null && user.getIsAdmin() == 1) {
            return "MANAGER";
        }
        if (roleCodes != null) {
            for (String code : roleCodes) {
                if (code == null) continue;
                String upper = code.trim().toUpperCase();
                if (upper.contains("QC")) {
                    return "QC";
                }
                if (upper.contains("BOSS")) {
                    return "BOSS";
                }
                if (upper.contains("PROD_MANAGER") || upper.contains("DIRECTOR")) {
                    return "MANAGER";
                }
                if (upper.contains("LEADER")) {
                    return "LEADER";
                }
            }
        }
        return StrUtil.isNotBlank(configured) ? configured : "WORKER";
    }
}
