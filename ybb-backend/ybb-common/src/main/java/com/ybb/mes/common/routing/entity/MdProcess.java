package com.ybb.mes.common.routing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工序字典主档 (对应表 md_process)
 * 可由技术科 / IE 在线配置，供工艺路线动态引用与快照复制
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_process")
public class MdProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户号
     */
    private String tenantId;

    /**
     * 所属大类ID (md_process_category.id)
     */
    private Long categoryId;

    /**
     * 工序编码 (如 CUT_MAIN, SEW_COLLAR)
     */
    private String processCode;

    /**
     * 工序名称
     */
    private String processName;

    /**
     * 参考标准工时 (秒)
     */
    private BigDecimal stdManHour;

    /**
     * 参考计件工价 (元/件)
     */
    private BigDecimal piecePrice;

    /**
     * 关联质检项编码列表 (逗号分隔，如 CUT_EDGE,CUT_SIZE)
     */
    private String qcItemCodes;

    /**
     * 大类内排序序号
     */
    private Integer sortNo;

    /**
     * 状态 1-启用 0-停用
     */
    private Integer status;

    /**
     * 备注说明
     */
    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    /**
     * 关联大类名称 (非数据库列，DTO/VO视图回显)
     */
    @TableField(exist = false)
    private String categoryName;

    /**
     * 关联大类编码 (非数据库列)
     */
    @TableField(exist = false)
    private String categoryCode;
}
