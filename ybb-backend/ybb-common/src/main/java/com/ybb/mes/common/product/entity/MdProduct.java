package com.ybb.mes.common.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品主档实体 (对应表 md_product，金蝶商品只读同步)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("md_product")
public class MdProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户ID */
    private String tenantId;

    /** 金蝶物料内码ID（业务唯一标识） */
    private String kdId;

    /** 业务编码（金蝶编码） */
    private String number;

    /** 商品名称 */
    private String name;

    /** 商品简称 */
    private String shortName;

    /** 规格型号 */
    private String model;

    /** 条形码 */
    private String barcode;

    /** 商品类型：1-普通 2-套装 3-服务 */
    private Integer checkType;

    /** 基本单位金蝶ID */
    private String baseUnitId;

    /** 基本单位名称 */
    private String baseUnitName;

    /** 品牌 */
    private String brandName;

    /** 默认仓库金蝶ID */
    private String stockId;

    /** 默认仓库名称 */
    private String stockName;

    /** 上级分类金蝶ID */
    private String parentId;

    /** 商品类别名称（金蝶冗余） */
    private String parentName;

    /** 商品类别编码（金蝶冗余） */
    private String parentNumber;

    /** 是否启用批次：1-是 0-否 */
    private Integer isBatch;

    /** 是否启用辅助属性：1-是 0-否 */
    private Integer isAsstAttr;

    /** 是否采购检验：1-是 0-否 */
    private Integer isPurInspect;

    /** 是否委外检验：1-是 0-否 */
    private Integer isSubmInspect;

    /** 是否生产检验：1-是 0-否 */
    private Integer isMoInspect;

    /** 是否自制：1-是 0-否 */
    private Integer isSelfRestraint;

    /** 是否显示辅助属性条码：1-是 0-否 */
    private Integer isShowAuxBarcode;

    /** 状态：1-启用 0-停用 */
    private Integer enable;

    /** 金蝶已删除/失效：1-是 0-否 */
    private Integer kdDeleted;

    /** 金蝶端更新时间 */
    private LocalDateTime kdModifyTime;

    /** 同步落地时间 */
    private LocalDateTime syncTime;

    /** 款式图片 */
    private String imageUrl;

    /** 商品多图列表（列表分页聚合回填，非数据库持久化字段） */
    @TableField(exist = false)
    private List<String> imageUrls;

    /** MES备注 */
    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
