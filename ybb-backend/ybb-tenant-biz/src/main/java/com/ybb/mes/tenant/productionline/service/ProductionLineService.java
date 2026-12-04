package com.ybb.mes.tenant.productionline.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.productionline.model.dto.ProductionLineSaveReq;
import com.ybb.mes.tenant.productionline.model.entity.ProductionLine;

import java.util.List;

public interface ProductionLineService {

    PageResult<ProductionLine> page(long current, long size, String keyword, String hangerBrand, String status);

    /** 启用的产线（供后续业务选择） */
    List<ProductionLine> options();

    void create(ProductionLineSaveReq req);

    void update(Long id, ProductionLineSaveReq req);

    void delete(Long id);
}
