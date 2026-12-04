package com.ybb.mes.tenant.basicdata.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * BOM 同步执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BomSyncResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 同步模式：FULL-全量, INCREMENTAL-增量 */
    private String mode;

    /** 金蝶返回的 BOM 总数 */
    private Integer totalCount;

    /** 成功落地条数 */
    private Integer successCount;

    /** 失败条数 */
    private Integer failCount;

    /** 耗时毫秒 */
    private Long costMs;

    /** 同步完成时间 */
    private LocalDateTime syncTime;
}
