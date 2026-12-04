package com.ybb.mes.adapter.kingdee.sdk.function;

import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 金蝶即时库存 SDK 应用门面 (基于标准 BaseRequest 体系与强类型模型)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryApplication {

    private final KingdeeSdkClient sdkClient;

    /**
     * 查询即时库存明细清单 (强类型 DTO)
     *
     * @param config 金蝶租户凭证配置 (由上层业务带入)
     * @param params 过滤入参
     * @return 强类型库存数据 (包含分录、总计、分页)
     */
    public InventoryQueryData queryInventory(KingdeeConfig config, InventoryQueryParams params) {
        InventoryQueryRequest request = new InventoryQueryRequest(params);
        InventoryQueryResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 查询库存明细失败: {}", desc);
            throw new BizException("查询金蝶库存失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 查询指定单物料的即时可用库存总数 (Fail-Open 安全设计)
     *
     * @param config     金蝶租户凭证配置 (由上层业务带入)
     * @param materialId 物料内码 ID
     * @return 可用库存基本单位总数
     */
    public BigDecimal getMaterialValidQty(KingdeeConfig config, String materialId) {
        if (config == null || materialId == null || materialId.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            InventoryQueryParams params = InventoryQueryParams.builder()
                    .filterMaterialId(List.of(materialId.trim()))
                    .page(1)
                    .pageSize(50)
                    .showZero(false)
                    .build();
            InventoryQueryData data = queryInventory(config, params);
            if (data == null || data.getRows() == null || data.getRows().isEmpty()) {
                return BigDecimal.ZERO;
            }
            BigDecimal totalValid = BigDecimal.ZERO;
            for (InventoryQueryRow row : data.getRows()) {
                if (row.getValidQty() != null) {
                    totalValid = totalValid.add(row.getValidQty());
                }
            }
            return totalValid;
        } catch (Exception e) {
            log.error("[Kingdee SDK] 物料 [{}] 查库存异常 (Fail-Open): {}", materialId, e.getMessage());
            return BigDecimal.ZERO;
        }
    }
}
