package com.ybb.mes.tenant.basicdata.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 生产任务单商品行 (mo_task_item)
 */
@Data
@TableName("mo_task_item")
public class MoTaskItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 本地 mo_task.id */
    private Long taskId;

    /** 金蝶任务单分录内码ID */
    private String kdEntryId;

    /** 分录项次 */
    private Integer seq;

    /** 商品金蝶ID */
    private String productId;

    /** 商品编码 */
    private String productNumber;

    /** 商品名称 */
    private String productName;

    /** 计量单位 */
    private String unitName;

    /** 计划生产数量 */
    private BigDecimal planQty;

    /** 已排产累计数量 */
    private BigDecimal scheduledQty;

    /** 行计划开工日期 */
    private LocalDate planStartDate;

    /** 行计划完工日期 */
    private LocalDate planEndDate;

    /** 提取的颜色文本描述 */
    private String colorText;

    /** 提取的尺码文本描述 */
    private String sizeText;

    /** 金蝶BOM内码ID */
    private String bomKdId;

    /** 金蝶BOM编码 */
    private String bomNumber;

    /** 分录自定义字段 JSON */
    private String itemCustomField;

    private String remark;
}
