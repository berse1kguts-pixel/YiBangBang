package com.ybb.mes.tenant.quality.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.quality.model.dto.QcItemSaveReq;
import com.ybb.mes.tenant.quality.model.entity.QcItem;

import java.util.List;

public interface QcItemService {

    /**
     * 分页查询质检项（若当前租户无数据自动注入标准预设）
     */
    PageResult<QcItem> page(long current, long size, String keyword, String category, String defectGrade, Integer status);

    /**
     * 按工段获取可用质检项列表（供方案制定下拉选择）
     */
    List<QcItem> listByCategory(String category);

    /**
     * 新增质检项
     */
    void create(QcItemSaveReq req);

    /**
     * 修改质检项
     */
    void update(Long id, QcItemSaveReq req);

    /**
     * 切换启停状态
     */
    void toggleStatus(Long id, Integer status);

    /**
     * 删除质检项
     */
    void delete(Long id);

    /**
     * 一键重置/恢复默认行业预设
     */
    void resetPresetItems();
}
