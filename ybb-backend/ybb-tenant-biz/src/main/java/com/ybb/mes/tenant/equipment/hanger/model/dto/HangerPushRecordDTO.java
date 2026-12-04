package com.ybb.mes.tenant.equipment.hanger.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 数采上报的单条产量作业数据
 */
@Data
public class HangerPushRecordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 源系统记录唯一标识(如SRS的nid, TGT的主键, 杰克的自增ID) */
    private String sourceRecordId;

    /** 制单号/生产任务单号(MONo / zdId) */
    private String moNo;

    /** 销售订单号(OrderNo / orderName) */
    private String orderNo;

    /** 款号(StyleNo / styleId) */
    private String styleNo;

    /** 款式描述 */
    private String styleDesc;

    /** 颜色编号 */
    private String colorNo;

    /** 颜色名称 */
    private String colorName;

    /** 尺码 */
    private String sizeName;

    /** 车间 */
    private String workShop;

    /** 产线/吊挂线别 */
    private String workLine;

    /** 工位号/机台号(StationID) */
    private String stationNo;

    /** 员工工号(EmpID / employeeId) */
    private String empId;

    /** 员工姓名(EmpName / employeeName) */
    private String empName;

    /** 工序代码(SeqCode / operationCode) */
    private String operationCode;

    /** 工序名称(SeqName / operationDesc) */
    private String operationName;

    /** 产出合格件数(默认为 1) */
    private Integer qty;

    /** 返工/不良件数 */
    private Integer failQty;

    /** 工价单价 */
    private BigDecimal payRate;

    /** 计件金额小计 */
    private BigDecimal totalMoney;

    /** 标准工时SAM */
    private BigDecimal sam;

    /** 工位打卡完成时间 */
    private LocalDateTime workTime;

    /** 开始作业时间 */
    private LocalDateTime beginTime;

    /** 结束作业时间 */
    private LocalDateTime endTime;

    /** 工时节拍耗时(秒) */
    private Integer cycleTimeSeconds;

    /** 吊挂衣架卡号 */
    private String rackCard;

    /** 原始报文字段快照扩展 (保留源系统未规整的全部字段) */
    private Map<String, Object> rawData;
}
