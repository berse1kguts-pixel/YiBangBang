package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.ProductionTeamSaveReq;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamEmployeeVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamVO;

public interface ProductionTeamService {

    PageResult<ProductionTeamVO> page(long current, long size, String keyword, String processCode, String status);

    /** 选择员工弹窗分页 */
    PageResult<ProductionTeamEmployeeVO> employeePage(long current, long size, String keyword);

    ProductionTeamVO detail(Long id);

    void create(ProductionTeamSaveReq req);

    void update(Long id, ProductionTeamSaveReq req);

    void delete(Long id);
}
