package com.ybb.mes.common.cad.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.common.cad.entity.CadConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户 WebCAD 配置 Mapper（admin / tenant 双端共用）
 */
@Mapper
public interface CadConfigMapper extends BaseMapper<CadConfig> {
}
