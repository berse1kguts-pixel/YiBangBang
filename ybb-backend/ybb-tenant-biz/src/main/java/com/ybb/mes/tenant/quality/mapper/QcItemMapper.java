package com.ybb.mes.tenant.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.quality.model.entity.QcItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 质检项标准字典 Mapper
 */
@Mapper
public interface QcItemMapper extends BaseMapper<QcItem> {
}
