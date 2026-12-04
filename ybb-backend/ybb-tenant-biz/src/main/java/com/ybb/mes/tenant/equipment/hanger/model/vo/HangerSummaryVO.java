package com.ybb.mes.tenant.equipment.hanger.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 吊挂生产大盘指标汇总
 */
@Data
public class HangerSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 今日吊挂总产量 */
    private Long todayOutputQty;

    /** 本周吊挂总产量 */
    private Long weekOutputQty;

    /** 本月吊挂总产量 */
    private Long monthOutputQty;

    /** 在线活跃工位数 */
    private Integer activeStationCount;

    /** 在线员工数 */
    private Integer activeWorkerCount;

    /** 今日计件总金额 */
    private BigDecimal todayTotalMoney;

    /** 人员产量排行榜 (前 10 名) */
    private List<HangerRankItemVO> topWorkerRankings;
}
