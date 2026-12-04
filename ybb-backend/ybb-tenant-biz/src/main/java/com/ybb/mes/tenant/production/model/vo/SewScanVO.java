package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 扫码解析结果：扎信息 + 该商品的工艺路线工序列表
 */
@Data
public class SewScanVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long bundleId;
    private String bundleNo;
    private String cutPlanNo;
    private String bedNo;
    private String productNumber;
    private String productName;
    private String colorName;
    private String sizeCode;

    /** 本扎成衣件数（报工数量自动带出） */
    private BigDecimal qty;

    /** 扎当前状态 */
    private String status;

    /** 所属班组（工作台/看板展示用） */
    private String teamName;

    /** 当前工序（工作台/看板展示用） */
    private String currentStepName;

    private Long routingId;
    private String routingName;

    /** 该商品的工艺路线工序（按 stepSeq 升序，含并行组与逐工序进度） */
    private List<SewStepVO> steps;

    /** 当前可报的工序单元序号（从该单元起连续选，不能跳） */
    private Integer activeUnitIndex;

    /** 本次报工数量上限（所选工序剩余数的最小值，供前端带出） */
    private BigDecimal reportableQty;
}
