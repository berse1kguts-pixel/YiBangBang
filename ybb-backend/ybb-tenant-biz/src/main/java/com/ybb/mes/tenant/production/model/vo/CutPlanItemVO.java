package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 裁剪配料明细
 */
@Data
public class CutPlanItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Integer seq;

    /** 床次序号 */
    private Integer bedIndex;

    private String materialNumber;

    private String materialName;

    /** 金蝶物料内码（供库存查询，前端不展示） */
    private String materialId;

    /** 规格型号 */
    private String model;

    private String unitName;

    private String machinepos;

    private BigDecimal unitDosage;

    private BigDecimal reqQty;

    /** 金蝶即时库存（按物料内码汇总） */
    private BigDecimal stockQty;

    /** 齐套状态：FULL 全部到货 / PARTIAL 部分到货 / NONE 无库存 / UNKNOWN 查询失败 */
    private String stockStatus;

    private String remark;
}
