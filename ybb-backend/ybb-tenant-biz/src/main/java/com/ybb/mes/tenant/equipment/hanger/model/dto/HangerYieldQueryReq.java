package com.ybb.mes.tenant.equipment.hanger.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 吊挂产量查询与排行条件
 */
@Data
public class HangerYieldQueryReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 吊挂品牌(SRS / JACK / TGT / TESHG) */
    private String hangerBrand;

    /** 生产单号/制单号 */
    private String moNo;

    /** 款号 */
    private String styleNo;

    /** 员工姓名或工号模糊搜索 */
    private String empKeyword;

    /** 工位号 */
    private String stationNo;

    /** 产线/线别 */
    private String workLine;

    /** 开始日期 (yyyy-MM-dd) */
    private LocalDate startDate;

    /** 结束日期 (yyyy-MM-dd) */
    private LocalDate endDate;

    /** 排行聚合周期: DAY(日), WEEK(周), MONTH(月) */
    private String periodType = "DAY";
}
