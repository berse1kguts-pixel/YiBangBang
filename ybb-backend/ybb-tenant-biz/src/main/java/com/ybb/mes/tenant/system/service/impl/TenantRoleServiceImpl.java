package com.ybb.mes.tenant.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysRoleMenu;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysRoleMenuMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.tenant.system.model.dto.TenantRoleSaveReq;
import com.ybb.mes.tenant.system.service.TenantMenuService;
import com.ybb.mes.tenant.system.service.TenantRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TenantRoleServiceImpl implements TenantRoleService {

    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final TenantMenuService tenantMenuService;

    @Override
    public PageResult<SysRole> page(long current, long size, String keyword, Integer status) {
        String tenantId = AuthContext.tenantId();
        IPage<SysRole> page = roleMapper.selectPage(new Page<>(current, size),
                Wrappers.<SysRole>lambdaQuery()
                        .eq(SysRole::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(SysRole::getRoleName, keyword)
                                .or().like(SysRole::getRoleCode, keyword))
                        .eq(status != null, SysRole::getStatus, status)
                        .orderByAsc(SysRole::getId));
        return PageResult.of(page);
    }

    @Override
    public List<SysRole> listEnabled() {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getTenantId, AuthContext.tenantId())
                .eq(SysRole::getStatus, 1)
                .orderByAsc(SysRole::getId));
    }

    @Override
    public void create(TenantRoleSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateCode(tenantId, req.getRoleCode(), null);

        SysRole role = new SysRole();
        role.setTenantId(tenantId);
        role.setRoleName(req.getRoleName());
        role.setRoleCode(req.getRoleCode());
        role.setRemark(req.getRemark());
        role.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        roleMapper.insert(role);
    }

    @Override
    public void update(Long id, TenantRoleSaveReq req) {
        String tenantId = AuthContext.tenantId();
        SysRole role = requireRole(tenantId, id);
        validateCode(tenantId, req.getRoleCode(), id);

        role.setRoleName(req.getRoleName());
        role.setRoleCode(req.getRoleCode());
        role.setRemark(req.getRemark());
        if (req.getStatus() != null) {
            role.setStatus(req.getStatus());
        }
        roleMapper.updateById(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireRole(tenantId, id);
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery()
                .eq(SysRoleMenu::getTenantId, tenantId)
                .eq(SysRoleMenu::getRoleId, id));
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getTenantId, tenantId)
                .eq(SysUserRole::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    public List<Long> menuIds(Long roleId) {
        String tenantId = AuthContext.tenantId();
        requireRole(tenantId, roleId);
        return roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .eq(SysRoleMenu::getTenantId, tenantId)
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long roleId, List<Long> menuIds) {
        String tenantId = AuthContext.tenantId();
        requireRole(tenantId, roleId);

        Set<Long> tenantMenuIds = new HashSet<>(tenantMenuService.tenantMenuIds(tenantId));
        List<Long> validIds = menuIds == null ? List.of() : menuIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .filter(tenantMenuIds::contains)
                .toList();
        if (menuIds != null && !menuIds.isEmpty() && validIds.size() != new HashSet<>(menuIds).size()) {
            throw new BizException("包含未授权给本租户的菜单");
        }

        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery()
                .eq(SysRoleMenu::getTenantId, tenantId)
                .eq(SysRoleMenu::getRoleId, roleId));
        for (Long menuId : validIds) {
            SysRoleMenu roleMenu = new SysRoleMenu();
            roleMenu.setTenantId(tenantId);
            roleMenu.setRoleId(roleId);
            roleMenu.setMenuId(menuId);
            roleMenuMapper.insert(roleMenu);
        }
    }

    private SysRole requireRole(String tenantId, Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null || !tenantId.equals(role.getTenantId())) {
            throw new BizException("角色不存在");
        }
        return role;
    }

    private void validateCode(String tenantId, String roleCode, Long selfId) {
        Long count = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getTenantId, tenantId)
                .eq(SysRole::getRoleCode, roleCode)
                .ne(selfId != null, SysRole::getId, selfId));
        if (count != null && count > 0) {
            throw new BizException("角色编码已存在");
        }
    }
}
