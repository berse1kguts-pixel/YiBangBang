package com.ybb.mes.tenant.outsource.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 委外加工单头 (os_outsource_order)
 *
 * <p>一张委外单包含多个扎包明细；回厂按「委外回收单」登记，支持部分回收。</p>
 */
@Data
@TableName("os_outsource_order")
public class OutsourceOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 委外单号（如 WJ20261202001） */
    private String orderNo;

    private Long factoryId;

    private String factoryName;

    /** 委外类型：SEWING/PRINTING/EMBROIDERY/WASHING/PLEATING/BEADING/OTHER */
    private String outsourceType;

    /** 外协加工工序/工艺 */
    private String processName;

    /** 工艺要求/加工说明 */
    private String processRequire;

    /** 工厂联系人快照 */
    private String contactPerson;

    /** 工厂联系电话快照 */
    private String contactPhone;

    /** 优先级：NORMAL / URGENT */
    private String priority;

    private LocalDate expectReturnTime;

    private LocalDateTime sendTime;

    private String sendBy;

    /**
     * DRAFT-待发出 / OUTSOURCING-委外中 / PARTIAL_RETURNED-部分回收 /
     * RETURNED-全部回收 / INSPECTED-已检合格 / REWORK-返工中 /
     * SCRAPPED-已报废 / CLOSED-已结束 / CANCELLED-已取消
     */
    private String status;

    private BigDecimal totalQty;

    private BigDecimal returnedQty;

    private BigDecimal inspectedQty;

    /** 质检汇总：PASS / REWORK / SCRAP */
    private String qcResult;

    private LocalDateTime lastReturnTime;

    private String remark;

    private String createdBy;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
