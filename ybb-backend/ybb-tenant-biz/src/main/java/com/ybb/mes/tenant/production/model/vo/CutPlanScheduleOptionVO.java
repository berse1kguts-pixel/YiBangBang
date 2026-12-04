package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 可创建裁剪计划的排产单（仅返回仍有未排数量的商品明细）
 */
@Data
public class CutPlanScheduleOptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String scheduleNo;

    private String status;

    /** 仍有剩余可排数量的商品名称汇总 */
    private String productSummary;

    private List<CutPlanScheduleItemOptionVO> items;
}
