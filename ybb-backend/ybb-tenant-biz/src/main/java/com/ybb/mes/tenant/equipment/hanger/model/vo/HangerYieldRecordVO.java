package com.ybb.mes.tenant.equipment.hanger.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 吊挂产量明细视图对象 (完全抹平多厂商差异)
 */
@Data
public class HangerYieldRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String hangerBrand;
    private String moNo;
    private String orderNo;
    private String styleNo;
    private String styleDesc;
    private String colorName;
    private String sizeName;
    private String workLine;
    private String stationNo;
    private String empId;
    private String empName;
    private String operationCode;
    private String operationName;
    private Integer qty;
    private Integer failQty;
    private BigDecimal payRate;
    private BigDecimal totalMoney;
    private BigDecimal sam;
    private LocalDateTime workTime;
    private Integer cycleTimeSeconds;
    private String rackCard;
}
