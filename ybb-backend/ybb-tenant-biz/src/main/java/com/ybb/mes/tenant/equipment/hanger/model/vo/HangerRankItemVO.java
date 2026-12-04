package com.ybb.mes.tenant.equipment.hanger.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 人员产量排行项 (日、周、月) - 对应需求“大数据看板分析：人员产量排行”
 */
@Data
public class HangerRankItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 排名 */
    private Integer rank;

    /** 员工工号 */
    private String empId;

    /** 员工姓名 */
    private String empName;

    /** 产线/吊挂线别 */
    private String workLine;

    /** 产出总件数 */
    private Long totalQty;

    /** 返修总件数 */
    private Long totalFailQty;

    /** 计件总金额 */
    private BigDecimal totalMoney;

    /** 标准总工时SAM */
    private BigDecimal totalSam;
}
