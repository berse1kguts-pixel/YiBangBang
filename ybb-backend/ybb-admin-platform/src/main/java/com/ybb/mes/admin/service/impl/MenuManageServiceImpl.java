package com.ybb.mes.admin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.admin.model.dto.MenuSaveReq;
import com.ybb.mes.admin.service.MenuManageService;
import com.ybb.mes.common.constant.MenuType;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.TreeUtil;
import com.ybb.mes.common.system.entity.SysMenu;
import com.ybb.mes.common.system.entity.SysRoleMenu;
import com.ybb.mes.common.system.entity.SysTenantMenu;
import com.ybb.mes.common.system.mapper.SysMenuMapper;
import com.ybb.mes.common.system.mapper.SysRoleMenuMapper;
import com.ybb.mes.common.system.mapper.SysTenantMenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MenuManageServiceImpl implements MenuManageService {

    private final SysMenuMapper menuMapper;
    private final SysTenantMenuMapper tenantMenuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    @Override
    public List<SysMenu> tree() {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
        return TreeUtil.buildMenuTree(menus);
    }

    @Override
    public void create(MenuSaveReq req) {
        validate(req, null);
        SysMenu menu = new SysMenu();
        apply(menu, req);
        menuMapper.insert(menu);
    }

    @Override
    public void update(Long id, MenuSaveReq req) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException("菜单不存在");
        }
        validate(req, id);
        apply(menu, req);
        menuMapper.updateById(menu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException("菜单不存在");
        }
        Long children = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("请先删除子菜单");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getMenuId, id));
        tenantMenuMapper.delete(Wrappers.<SysTenantMenu>lambdaQuery().eq(SysTenantMenu::getMenuId, id));
        menuMapper.deleteById(id);
    }

    private void validate(MenuSaveReq req, Long selfId) {
        if (!MenuType.DIR.equals(req.getMenuType()) && !MenuType.MENU.equals(req.getMenuType())) {
            throw new BizException("菜单类型不合法");
        }
        if (MenuType.MENU.equals(req.getMenuType()) && (req.getRoutePath() == null || req.getRoutePath().isBlank())) {
            throw new BizException("菜单类型需填写路由地址");
        }

        Long sameCode = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getMenuCode, req.getMenuCode())
                .ne(selfId != null, SysMenu::getId, selfId));
        if (sameCode != null && sameCode > 0) {
            throw new BizException("菜单编码已存在");
        }

        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        if (parentId != 0L) {
            if (selfId != null && parentId.equals(selfId)) {
                throw new BizException("上级菜单不能选择自身");
            }
            SysMenu parent = menuMapper.selectById(parentId);
            if (parent == null) {
                throw new BizException("上级菜单不存在");
            }
            if (MenuType.MENU.equals(parent.getMenuType())) {
                throw new BizException("仅目录类型可挂载子菜单");
            }
            if (selfId != null && isDescendant(parentId, selfId)) {
                throw new BizException("上级菜单不能选择自身子级");
            }
        }
    }

    private boolean isDescendant(Long parentId, Long selfId) {
        Long cursor = parentId;
        int guard = 0;
        while (cursor != null && cursor != 0L && guard++ < 50) {
            if (cursor.equals(selfId)) {
                return true;
            }
            SysMenu node = menuMapper.selectById(cursor);
            if (node == null) {
                return false;
            }
            cursor = node.getParentId();
        }
        return false;
    }

    private void apply(SysMenu menu, MenuSaveReq req) {
        menu.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        menu.setMenuName(req.getMenuName());
        menu.setMenuCode(req.getMenuCode());
        menu.setMenuType(req.getMenuType());
        menu.setRoutePath(req.getRoutePath());
        menu.setIcon(req.getIcon());
        menu.setSortNo(req.getSortNo() == null ? 0 : req.getSortNo());
        menu.setVisible(req.getVisible() == null ? 1 : req.getVisible());
        menu.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        menu.setRemark(req.getRemark());
    }
}
