package com.ybb.mes.tenant.system.service;

import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.system.entity.SysMenu;

import java.util.List;

public interface TenantMenuService {

    /** 当前用户可见菜单树 */
    List<SysMenu> myMenus(LoginUser user);

    /** 租户已授权菜单树（角色授权时使用） */
    List<SysMenu> tenantMenuTree(String tenantId);

    /** 租户已授权菜单ID */
    List<Long> tenantMenuIds(String tenantId);
}
