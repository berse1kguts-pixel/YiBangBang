package com.ybb.mes.tenant.support.kingdee;

import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryRow;
import com.ybb.mes.tenant.production.model.vo.MaterialStockVO;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 商品/物料实时库存查询（金蝶即时库存 /jdy/v2/inv/inv_inventory_ims）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KingdeeInventoryService {

    private static final int CHUNK_SIZE = 100;

    private final KingdeeConnector kingdeeConnector;
    private final KdCredentialProvider credentialProvider;

    /**
     * 查询实时库存明细。materialIds 与 search 二选一，均传时按物料ID优先。
     *
     * @param tenantId    租户ID
     * @param materialIds 物料金蝶内码ID集合
     * @param search      商品名称/编码模糊搜索
     * @return 库存分录行（含即时库存 qty 与可用库存 validQty）
     */
    public List<MaterialStockVO> queryRealtime(String tenantId, List<String> materialIds, String search) {
        KingdeeConfig config = credentialProvider.load(tenantId);
        List<String> ids = materialIds == null ? Collections.emptyList()
                : materialIds.stream().filter(id -> id != null && !id.isBlank()).distinct().toList();

        List<MaterialStockVO> result = new ArrayList<>();
        if (!ids.isEmpty()) {
            for (int from = 0; from < ids.size(); from += CHUNK_SIZE) {
                List<String> chunk = ids.subList(from, Math.min(from + CHUNK_SIZE, ids.size()));
                result.addAll(query(config, chunk, null));
            }
        } else if (search != null && !search.isBlank()) {
            result.addAll(query(config, null, search.trim()));
        }
        return result;
    }

    private List<MaterialStockVO> query(KingdeeConfig config, List<String> materialIds, String search) {
        InventoryQueryParams params = InventoryQueryParams.builder()
                .page(1)
                .pageSize(1000)
                .filterMaterialId(materialIds)
                .search(search)
                .showZero(false)
                .build();
        InventoryQueryData data = kingdeeConnector.inventory(config).query(params);
        if (data == null || data.getRows() == null) {
            return Collections.emptyList();
        }
        List<MaterialStockVO> rows = new ArrayList<>();
        for (InventoryQueryRow row : data.getRows()) {
            MaterialStockVO vo = new MaterialStockVO();
            vo.setMaterialId(row.getMaterialId());
            vo.setMaterialNumber(row.getMaterialNumber());
            vo.setMaterialName(row.getMaterialName());
            vo.setStockId(row.getStockId());
            vo.setStockName(row.getStockName());
            vo.setBatchNo(row.getBatchNo());
            vo.setUnitName(row.getBaseUnitName());
            vo.setQty(nvl(row.getQty()));
            vo.setValidQty(nvl(row.getValidQty()));
            rows.add(vo);
        }
        return rows;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
