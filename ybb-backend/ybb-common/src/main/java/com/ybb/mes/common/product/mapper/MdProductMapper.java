package com.ybb.mes.common.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.common.product.entity.MdProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MdProductMapper extends BaseMapper<MdProduct> {

    /**
     * 批量幂等写入（唯一键 tenant_id + kd_id），已存在则覆盖金蝶字段
     */
    int batchUpsert(@Param("list") List<MdProduct> list);
}
