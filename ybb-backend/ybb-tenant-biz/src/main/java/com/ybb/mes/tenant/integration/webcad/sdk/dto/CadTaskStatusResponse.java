package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.ybb.mes.tenant.integration.webcad.sdk.WebCadResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 查询转码任务结果响应（bizData 为 {@link CadConvertData}）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CadTaskStatusResponse extends WebCadResponse<CadConvertData> {
}
