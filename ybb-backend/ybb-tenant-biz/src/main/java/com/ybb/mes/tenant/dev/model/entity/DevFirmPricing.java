package com.ybb.mes.tenant.dev.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成本核价与出厂确价 (dev_firm_pricing)
 *
 * <p>BOM 明细为 JSON 列，Java 侧以 String 承接；各费用小计在 Service 层计算后落库。
 */
@Data
@TableName("dev_firm_pricing")
public class DevFirmPricing implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long productDevelopmentId;

    private String fabricBomJson;

    private String accessoryBomJson;

    private String styleColors;

    private String styleSizes;

    private BigDecimal fabricCost;

    private BigDecimal accessoryCost;

    private BigDecimal processingFee;

    private BigDecimal patternFee;

    private BigDecimal logisticsFee;

    private BigDecimal otherFee;

    /** 单件基准总成本价 = 面料 + 辅料 + 加工 + 制版 + 物流 + 其他 */
    private BigDecimal unitBasePrice;

    private BigDecimal suggestSellingPrice;

    /** DRAFT / CONFIRMED */
    private String status;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
