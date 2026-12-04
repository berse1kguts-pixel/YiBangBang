package com.ybb.mes.tenant.equipment.hanger.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushRequest;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerPushResponse;
import com.ybb.mes.tenant.equipment.hanger.model.dto.HangerYieldQueryReq;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerRankItemVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerSummaryVO;
import com.ybb.mes.tenant.equipment.hanger.model.vo.HangerYieldRecordVO;

import java.util.List;

/**
 * 吊挂生产与产量服务接口
 */
public interface HangerProductionService {

    /**
     * 接收现场数采工具上报的数据并幂等落盘
     */
    HangerPushResponse ingestPushData(HangerPushRequest request);

    /**
     * 分页查询吊挂产量明细流水
     */
    PageResult<HangerYieldRecordVO> pageYield(long current, long size, HangerYieldQueryReq query);

    /**
     * 获取吊挂生产大盘指标与产量汇总
     */
    HangerSummaryVO getSummary(String workLine);

    /**
     * 查询人员产量排行榜 (日、周、月)
     */
    List<HangerRankItemVO> getWorkerRankings(HangerYieldQueryReq query);

    /**
     * 导出吊挂产量流水为 CSV / Excel 字节流
     */
    byte[] exportYieldCsv(HangerYieldQueryReq query);
}
