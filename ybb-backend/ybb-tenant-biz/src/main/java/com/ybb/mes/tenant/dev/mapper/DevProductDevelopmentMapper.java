package com.ybb.mes.tenant.dev.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 产品开发与设计项目 Mapper
 */
@Mapper
public interface DevProductDevelopmentMapper extends BaseMapper<DevProductDevelopment> {

    /**
     * 待审版任务分页（条件写在 XML，避免 Java 侧拼装复杂 OR 条件）
     */
    IPage<DevProductDevelopment> selectPendingPage(IPage<?> page,
                                                   @Param("tenantId") String tenantId,
                                                   @Param("developWave") String developWave,
                                                   @Param("keyword") String keyword);
}
