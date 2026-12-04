package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.ybb.mes.tenant.integration.webcad.sdk.WebCadResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * DWG/DXF 转 OCF 响应实体（对标金蝶 MaterialSaveResponse）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CadConvertResponse extends WebCadResponse<CadConvertData> {
}
