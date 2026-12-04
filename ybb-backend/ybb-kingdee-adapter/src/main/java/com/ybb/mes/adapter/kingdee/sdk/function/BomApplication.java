package com.ybb.mes.adapter.kingdee.sdk.function;

import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 金蝶云 BOM 单 SDK 应用门面
 * 提供物料清单强类型查询方法，彻底杜绝业务层拼装 URL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BomApplication {

    private final KingdeeSdkClient sdkClient;

    /**
     * 分页查询 BOM 单列表
     */
    public BomListData getBomList(KingdeeConfig config, BomListParams params) {
        BomListRequest request = new BomListRequest(params);
        BomListResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 查询 BOM 列表失败: {}", desc);
            throw new BizException("查询金蝶 BOM 列表失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 获取指定 BOM 单详情 (用料配方完整明细)
     *
     * @param id     BOM 单金蝶内码 ID (id 与 number 二选一)
     * @param number BOM 单编号
     */
    public BomDetailData getBomDetail(KingdeeConfig config, String id, String number) {
        BomDetailRequest request = new BomDetailRequest(id, number);
        BomDetailResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 查询 BOM 详情失败 (id={}, number={}): {}", id, number, desc);
            throw new BizException("查询金蝶 BOM 详情失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 按成衣款式/产品反查关联的 BOM
     *
     * @param materialId 父件成衣物料 ID
     */
    public BomQueryData queryByProduct(KingdeeConfig config, String materialId) {
        BomQueryRequest request = new BomQueryRequest(materialId);
        BomQueryResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 按产品反查 BOM 失败 (materialId={}): {}", materialId, desc);
            throw new BizException("按产品查询金蝶 BOM 失败: " + desc);
        }
        return response.getData();
    }
}
