package com.ybb.mes.tenant.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.common.system.entity.SysCodeSequence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysCodeSequenceMapper extends BaseMapper<SysCodeSequence> {

    /**
     * CAS 原子更新序列号与版本号
     */
    @Update("UPDATE sys_code_sequence SET current_seq = #{nextSeq}, current_date_str = #{dateStr}, version = version + 1 " +
            "WHERE id = #{id} AND version = #{version}")
    int casUpdateSeq(@Param("id") Long id,
                     @Param("nextSeq") Long nextSeq,
                     @Param("dateStr") String dateStr,
                     @Param("version") Long version);
}
