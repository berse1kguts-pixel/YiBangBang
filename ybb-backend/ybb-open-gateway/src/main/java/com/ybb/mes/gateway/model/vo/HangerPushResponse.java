package com.ybb.mes.gateway.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 吊挂数采批量上报响应实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "吊挂数采上报响应")
public class HangerPushResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "批次流水号", example = "a1b2c3d4...")
    private String batchId;

    @Schema(description = "接收总记录数", example = "50")
    private Integer totalReceived;

    @Schema(description = "入库成功数", example = "50")
    private Integer successCount;

    @Schema(description = "忽略或异常数", example = "0")
    private Integer ignoredCount;
}
