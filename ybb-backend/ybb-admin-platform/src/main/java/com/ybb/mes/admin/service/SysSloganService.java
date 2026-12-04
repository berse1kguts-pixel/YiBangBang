package com.ybb.mes.admin.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysSlogan;

/**
 * 工位端提示语管理（平台级全局，所有租户共用）
 */
public interface SysSloganService {

    PageResult<SysSlogan> page(String scene, long page, long size);

    SysSlogan save(SysSlogan req);

    void update(Long id, SysSlogan req);

    void delete(Long id);
}
