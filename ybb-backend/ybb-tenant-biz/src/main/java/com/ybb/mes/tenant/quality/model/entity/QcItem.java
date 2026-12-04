package com.ybb.mes.tenant.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 质检项标准字典
 */
@Data
@TableName("qc_item")
public class QcItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 质检项编码，如 CUT_EDGE, SEW_STITCH */
    private String itemCode;

    /** 质检项名称，如 裁片刀口与层差、跳针断线 */
    private String itemName;

    /** 所属工段：CUTTING-裁剪, SEWING-缝制, IRONING-整烫, PACKING-包装, SAFETY-安全特检, GENERAL-通用 */
    private String category;

    /** 检验方式：VISUAL-感官目测, RULER-钢尺测量, INSTRUMENT-仪器检针, HAND-手感触摸 */
    private String checkMethod;

    /** 检验标准/合格判定要求 */
    private String standardDesc;

    /** 缺陷等级：CRITICAL-致命缺陷(一票否决), MAJOR-严重缺陷, MINOR-轻微缺陷 */
    private String defectGrade;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
