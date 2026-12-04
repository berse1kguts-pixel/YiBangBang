package com.ybb.mes.adapter.kingdee.sdk.function;

import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail.MeasureUnitDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail.MeasureUnitDetailParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail.MeasureUnitDetailRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail.MeasureUnitDetailResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 金蝶计量单位 SDK 应用门面。
 *
 * <p>金蝶物料/BOM 只返回计量单位 ID（base_unit_id / material_unit_id），
 * 需要用 /jdy/v2/bd/measure_unit_detail 换取可读名称，这里做进程内缓存避免重复请求。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MeasureUnitApplication {

    private static final Map<String, String> NAME_CACHE = new ConcurrentHashMap<>();

    private final KingdeeSdkClient sdkClient;

    /**
     * 查询计量单位详情（id 与 number 二选一）
     */
    public MeasureUnitDetailData getDetail(KingdeeConfig config, String id, String number) {
        MeasureUnitDetailParams params = MeasureUnitDetailParams.builder()
                .id(id)
                .number(number)
                .build();
        MeasureUnitDetailResponse response = sdkClient.execute(config, new MeasureUnitDetailRequest(params));
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            throw new BizException("查询金蝶计量单位失败: " + desc);
        }
        return response.getData();
    }

    public MeasureUnitDetailData getDetail(KingdeeConfig config, String id) {
        return getDetail(config, id, null);
    }

    /**
     * 按计量单位 ID 换取名称（带缓存；查询失败返回 null，不阻断主流程）
     */
    public String getName(KingdeeConfig config, String unitId) {
        if (config == null || unitId == null || unitId.trim().isEmpty()) {
            return null;
        }
        String key = (config.getClientId() == null ? "" : config.getClientId()) + ":" + unitId.trim();
        String cached = NAME_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            MeasureUnitDetailData data = getDetail(config, unitId.trim(), null);
            if (data != null && data.getName() != null && !data.getName().trim().isEmpty()) {
                NAME_CACHE.put(key, data.getName().trim());
                return data.getName().trim();
            }
        } catch (Exception e) {
            log.warn("[Kingdee SDK] 计量单位 [{}] 查询失败: {}", unitId, e.getMessage());
        }
        return null;
    }
}
