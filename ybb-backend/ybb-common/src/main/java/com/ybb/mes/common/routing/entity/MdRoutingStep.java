package com.ybb.mes.common.routing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工艺路线工序分录 (对应表 md_routing_step)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_routing_step")
public class MdRoutingStep implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /**
     * 所属工艺路线ID
     */
    private Long routingId;

    /**
     * 工序字典引用ID (md_process.id)
     */
    private Long processId;

    /**
     * 所属工艺大类ID (md_process_category.id)
     */
    private Long categoryId;

    /**
     * 所属工艺大类名称快照 (裁剪 / 缝制 / 包装)
     */
    private String categoryName;

    /**
     * 工序号 / 顺序
     */
    private Integer stepSeq;

    /**
     * 工序编码
     */
    private String stepCode;

    /**
     * 工序名称 (如 裁床裁剪, 前片车缝, 领边拼缝, 大身整烫)
     */
    private String stepName;

    /**
     * 标准工时 (秒/分)
     */
    private BigDecimal stdManHour;

    /**
     * 计件单价 (元/件)
     */
    private BigDecimal piecePrice;

    /**
     * 是否质量关键控制点 (1-是, 0-否)
     */
    private Integer isQcPoint;

    /**
     * 关联质检项编码列表 (逗号分隔，如 CUT_EDGE,CUT_SIZE)
     */
    private String qcItemCodes;

    /**
     * 关联质检方案ID (md_qc_plan.id)
     */
    private Long qcPlanId;

    /**
     * 关联质检方案名称快照
     */
    private String qcPlanName;

    /**
     * 备注
     */
    private String remark;

    /**
     * 并行分支组标识 (相同非空字符串的 steps 属于同一并行组，null 表示顺序节点)
     */
    private String parallelGroup;

    /**
     * 工序投料物料配置JSON (包含物料编码、名称、单件定额、损耗率、投料备注等)
     */
    private String materialJson;
}
