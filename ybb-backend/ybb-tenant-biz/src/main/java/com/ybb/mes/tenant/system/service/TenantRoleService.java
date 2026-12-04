package com.ybb.mes.tenant.system.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.tenant.system.model.dto.TenantRoleSaveReq;

import java.util.List;

public interface TenantRoleService {

    PageResult<SysRole> page(long current, long size, String keyword, Integer status);

    List<SysRole> listEnabled();

    void create(TenantRoleSaveReq req);

    void update(Long id, TenantRoleSaveReq req);

    void delete(Long id);

    List<Long> menuIds(Long roleId);

    void assignMenus(Long roleId, List<Long> menuIds);
}
