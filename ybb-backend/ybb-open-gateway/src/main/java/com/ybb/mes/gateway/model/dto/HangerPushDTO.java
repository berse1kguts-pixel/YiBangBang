package com.ybb.mes.gateway.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 吊挂数采推送请求实体
 */
@Data
@Schema(description = "吊挂数采批量上报实体")
public class HangerPushDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "吊挂品牌：JACK / SUNSTAR / TAOKA / OTHER", example = "JACK")
    private String hangerBrand;

    @Schema(description = "产线名称", example = "1号智能吊挂线")
    private String lineName;

    @Schema(description = "批次号，客户端不传时服务端自动生成UUID")
    private String batchId;

    @Schema(description = "生产产量流水明细列表")
    private List<HangerRecordDTO> records;

    @Data
    @Schema(description = "单条吊挂过站工序记录")
    public static class HangerRecordDTO implements Serializable {
        private static final long serialVersionUID = 1L;

        private String sourceRecordId;
        private String moNo;
        private String moCode;
        private String orderNo;
        private String workOrderCode;
        private String styleNo;
        private String styleCode;
        private String styleDesc;
        private String colorNo;
        private String colorName;
        private String sizeName;
        private String workShop;
        private String workLine;
        private String stationNo;
        private String stationCode;
        private String empId;
        private String employeeCode;
        private String empName;
        private String employeeName;
        private String operationCode;
        private String operationName;
        private Integer qty;
        private Integer quantity;
        private Integer failQty;
        private BigDecimal payRate;
        private BigDecimal standardPrice;
        private BigDecimal totalMoney;
        private BigDecimal sam;
        private String workTime;
        private String recordTime;
        private String beginTime;
        private String endTime;
        private Integer cycleTimeSeconds;
        private String rackCard;
        private Object rawData;
    }
}
