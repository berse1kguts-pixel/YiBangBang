package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品同步执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSyncResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 同步模式：FULL-全量, INCREMENTAL-增量 */
    private String mode;

    /** 拉取到的商品条数 */
    private Integer productCount;

    /** 同步的商品类别数 */
    private Integer categoryCount;

    /** 同步的辅助属性维度数 */
    private Integer auxTypeCount;

    /** 同步的辅助属性值数 */
    private Integer auxValueCount;

    /** 拉取辅助属性详情的商品数 */
    private Integer detailCount;

    /** 全量对账标记为金蝶已删除的商品数 */
    private Integer deletedCount;

    /** 失败条数 */
    private Integer failCount;

    /** 耗时毫秒 */
    private Long costMs;

    /** 同步完成时间 */
    private LocalDateTime syncTime;
}
