package com.ybb.mes.admin.service;

import com.ybb.mes.admin.model.dto.TenantKingdeeConfigReq;
import com.ybb.mes.admin.model.dto.TenantSaveReq;
import com.ybb.mes.admin.model.vo.TenantKingdeeConfigVO;
import com.ybb.mes.admin.model.vo.KingdeeTestResult;
import com.ybb.mes.admin.model.vo.SyncAuthResult;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysMenu;
import com.ybb.mes.common.system.entity.SysTenant;

import java.util.List;

public interface TenantManageService {

    PageResult<SysTenant> page(long current, long size, String keyword, Integer status);

    void create(TenantSaveReq req);

    void update(Long id, TenantSaveReq req);

    void updateStatus(Long id, Integer status);

    void delete(Long id);

    List<Long> getMenuIds(Long id);

    void assignMenus(Long id, List<Long> menuIds);

    List<SysMenu> menuTree();

    TenantKingdeeConfigVO getKingdeeConfig(Long id);

    void saveKingdeeConfig(Long id, TenantKingdeeConfigReq req);

    KingdeeTestResult testKingdeeConfig(Long id, TenantKingdeeConfigReq req);

    SyncAuthResult syncKingdeeAuth(Long id);

    void resetAdminPassword(Long id, String password);
}
