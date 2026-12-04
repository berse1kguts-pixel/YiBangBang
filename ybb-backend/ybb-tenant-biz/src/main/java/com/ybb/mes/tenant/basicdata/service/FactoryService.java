package com.ybb.mes.tenant.basicdata.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.basicdata.model.dto.FactorySaveDTO;
import com.ybb.mes.tenant.basicdata.model.entity.Factory;

import java.util.List;

/**
 * 外协加工厂档案服务
 */
public interface FactoryService {

    PageResult<Factory> page(long page, long size, String keyword, String status);

    /** 启用状态的下拉选项（供委外加工登记选择） */
    List<Factory> options();

    void create(FactorySaveDTO dto);

    void update(Long id, FactorySaveDTO dto);

    void toggleStatus(Long id, String status);

    void delete(Long id);
}
