package com.ybb.mes.tenant.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.system.TreeUtil;
import com.ybb.mes.common.system.entity.SysMenu;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysRoleMenu;
import com.ybb.mes.common.system.entity.SysTenantMenu;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysMenuMapper;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysRoleMenuMapper;
import com.ybb.mes.common.system.mapper.SysTenantMenuMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.tenant.system.service.TenantMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TenantMenuServiceImpl implements TenantMenuService {

    private final SysMenuMapper menuMapper;
    private final SysTenantMenuMapper tenantMenuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    @Override
    public List<SysMenu> myMenus(LoginUser user) {
        String tenantId = user.getTenantId();
        List<Long> tenantMenuIds = tenantMenuIds(tenantId);
        if (tenantMenuIds.isEmpty()) {
            return List.of();
        }

        Set<Long> allowed = new HashSet<>(tenantMenuIds);
        if (!user.isAdmin()) {
            Set<Long> roleMenuIds = roleMenuIds(tenantId, user.getUserId());
            allowed.retainAll(roleMenuIds);
        }
        if (allowed.isEmpty()) {
            return List.of();
        }

        List<SysMenu> tenantMenus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .in(SysMenu::getId, tenantMenuIds)
                .eq(SysMenu::getStatus, 1));
        // 自动补齐已授权菜单的上级目录，避免子菜单失去父级
        Set<Long> withParents = withAncestors(allowed, tenantMenus);
        List<SysMenu> visible = tenantMenus.stream()
                .filter(menu -> withParents.contains(menu.getId()))
                .toList();
        return TreeUtil.buildMenuTree(visible);
    }

    @Override
    public List<SysMenu> tenantMenuTree(String tenantId) {
        List<Long> ids = tenantMenuIds(tenantId);
        if (ids.isEmpty()) {
            return List.of();
        }
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .in(SysMenu::getId, ids)
                .eq(SysMenu::getStatus, 1)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
        return TreeUtil.buildMenuTree(menus);
    }

    @Override
    public List<Long> tenantMenuIds(String tenantId) {
        return tenantMenuMapper.selectList(Wrappers.<SysTenantMenu>lambdaQuery()
                        .eq(SysTenantMenu::getTenantId, tenantId))
                .stream().map(SysTenantMenu::getMenuId).toList();
    }

    private Set<Long> roleMenuIds(String tenantId, Long userId) {
        List<Long> roleIds = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                        .eq(SysUserRole::getTenantId, tenantId)
                        .eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return Set.of();
        }
        List<Long> enabledRoleIds = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .in(SysRole::getId, roleIds)
                        .eq(SysRole::getStatus, 1))
                .stream().map(SysRole::getId).toList();
        if (enabledRoleIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .in(SysRoleMenu::getRoleId, enabledRoleIds))
                .stream().map(SysRoleMenu::getMenuId).toList());
    }

    private Set<Long> withAncestors(Set<Long> menuIds, List<SysMenu> tenantMenus) {
        Map<Long, Long> parentMap = new HashMap<>();
        for (SysMenu menu : tenantMenus) {
            parentMap.put(menu.getId(), menu.getParentId());
        }
        Set<Long> result = new HashSet<>(menuIds);
        for (Long menuId : menuIds) {
            Long parentId = parentMap.get(menuId);
            int guard = 0;
            while (parentId != null && parentId != 0L && guard++ < 20) {
                result.add(parentId);
                parentId = parentMap.get(parentId);
            }
        }
        return result;
    }
}
