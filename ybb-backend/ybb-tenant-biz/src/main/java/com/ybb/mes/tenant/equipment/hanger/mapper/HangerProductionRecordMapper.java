package com.ybb.mes.tenant.equipment.hanger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerYieldQueryReq;
import com.ybb.mes.tenant.equipment.hanger.model.entity.HangerProductionRecord;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerRankItemVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerYieldRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 吊挂产量记录 Mapper
 */
@Mapper
public interface HangerProductionRecordMapper extends BaseMapper<HangerProductionRecord> {

    /**
     * 批量幂等新增或更新 (ON DUPLICATE KEY UPDATE)
     */
    int batchUpsert(@Param("records") List<HangerProductionRecord> records);

    /**
     * 分页查询产量流水
     */
    IPage<HangerYieldRecordVO> selectYieldPage(Page<?> page,
                                              @Param("tenantId") String tenantId,
                                              @Param("query") HangerYieldQueryReq query);

    /**
     * 条件查询产量流水全量(导出Excel用)
     */
    List<HangerYieldRecordVO> selectYieldList(@Param("tenantId") String tenantId,
                                             @Param("query") HangerYieldQueryReq query);

    /**
     * 人员产量排行 (日/周/月)
     */
    List<HangerRankItemVO> selectWorkerRankings(@Param("tenantId") String tenantId,
                                                @Param("query") HangerYieldQueryReq query,
                                                @Param("limit") Integer limit);
}
