package com.ybb.mes.tenant.dev.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.dev.model.dto.DevProjectSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.model.vo.DevProjectDetailVO;

import java.util.List;

/**
 * 产品开发 / 项目立项业务
 */
public interface DevProjectService {

    PageResult<DevProductDevelopment> page(long current, long size, String developWave,
                                           String reviewStatus, String keyword);

    DevProjectDetailVO detail(Long id);

    Long create(DevProjectSaveReq req);

    void update(Long id, DevProjectSaveReq req);

    void delete(Long id);

    /** 已有开发波段，供筛选下拉使用 */
    List<String> listWaves();

    /** 按租户 + 主键取项目，跨租户访问直接拒绝 */
    DevProductDevelopment require(Long id);
}
