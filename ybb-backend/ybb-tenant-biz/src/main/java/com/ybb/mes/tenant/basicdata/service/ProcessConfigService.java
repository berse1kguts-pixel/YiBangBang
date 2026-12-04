package com.ybb.mes.tenant.basicdata.service;

import com.ybb.mes.common.routing.entity.MdProcess;
import com.ybb.mes.common.routing.entity.MdProcessCategory;
import com.ybb.mes.tenant.basicdata.model.dto.ProcessSaveDTO;
import com.ybb.mes.tenant.basicdata.model.dto.RoutingStepsSaveDTO;

import java.util.List;

/**
 * 工序字典配置与工艺路线步骤编排业务服务
 */
public interface ProcessConfigService {

    /**
     * 查询工艺大类列表 (按 sortNo 升序)
     */
    List<MdProcessCategory> getCategories(String tenantId);

    /**
     * 新增或编辑工艺大类
     */
    void saveCategory(String tenantId, MdProcessCategory category);

    /**
     * 删除工艺大类 (有工序引用时拒绝)
     */
    void deleteCategory(String tenantId, Long categoryId);

    /**
     * 查询工序字典列表 (支持大类筛选、启用过滤)
     */
    List<MdProcess> getProcesses(String tenantId, Long categoryId, Boolean includeDisabled);

    /**
     * 新增或编辑工序
     */
    void saveProcess(String tenantId, ProcessSaveDTO dto);

    /**
     * 删除工序 (若已被路线引用则转为停用 status=0)
     */
    void deleteProcess(String tenantId, Long processId);

    /**
     * 幂等初始化预置三大类与制衣标准工序
     */
    void initDefaultProcess(String tenantId);

    /**
     * 款式工艺路线整表保存 (重编 stepSeq, 自动汇总工时工价快照)
     */
    void saveRoutingSteps(String tenantId, RoutingStepsSaveDTO dto);
}
