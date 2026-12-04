package com.ybb.mes.tenant.system.service;

import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.tenant.system.model.dto.TenantDeptSaveReq;

import java.util.List;

public interface TenantDeptService {

    List<SysDept> tree();

    void create(TenantDeptSaveReq req);

    void update(Long id, TenantDeptSaveReq req);

    void delete(Long id);

    java.util.List<java.util.Map<String, Object>> getQcInspectors();
}
