package com.ybb.mes.tenant.system.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.system.model.dto.TenantUserSaveReq;
import com.ybb.mes.tenant.system.model.vo.TenantUserVO;

public interface TenantUserService {

    PageResult<TenantUserVO> page(long current, long size, String keyword, Long deptId, Integer status);

    void create(TenantUserSaveReq req);

    void update(Long id, TenantUserSaveReq req);

    void resetPassword(Long id, String password);

    void updateStatus(Long id, Integer status);

    void delete(Long id);
}
