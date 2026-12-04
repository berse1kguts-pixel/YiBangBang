package com.ybb.mes.tenant.equipment.hanger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 统一吊挂工位作业与产量流水表 (支持圣瑞斯/杰克/特高特/特盛标准归一化)
 */
@Data
@TableName("hanger_production_record")
public class HangerProductionRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 吊挂厂商: SRS / JACK / TGT / TESHG */
    private String hangerBrand;

    /** 数采批次号 */
    private String batchId;

    /** 源系统记录唯一标识(nid/主键ID) */
    private String sourceRecordId;

    /** 生产任务单号/制单号 */
    private String moNo;

    /** 销售订单号 */
    private String orderNo;

    /** 款号 */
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

    /** 工位号/机台号 */
    private String stationNo;

    /** 员工工号 */
    private String empId;

    /** 员工姓名 */
    private String empName;

    /** 工序代码 */
    private String operationCode;

    /** 工序名称 */
    private String operationName;

    /** 产出合格件数 */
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

    /** 开始时间 */
    private LocalDateTime beginTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 工时节拍耗时(秒) */
    private Integer cycleTimeSeconds;

    /** 吊挂衣架卡号 */
    private String rackCard;

    /** 源系统原始扩展JSON快照 */
    private String rawData;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
