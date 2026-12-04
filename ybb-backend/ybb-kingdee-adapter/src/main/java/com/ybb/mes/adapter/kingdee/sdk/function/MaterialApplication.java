package com.ybb.mes.adapter.kingdee.sdk.function;

import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.core.KingdeeSdkClient;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type.AuxTypeListRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type.AuxTypeListResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type.AuxTypeListRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueListRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueListResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueListRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.detail.MaterialDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.detail.MaterialDetailRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.detail.MaterialDetailResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveResponse;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate.CommonOperateData;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate.CommonOperateParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate.CommonOperateRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate.CommonOperateResponse;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 金蝶商品物料与辅助属性 SDK 应用门面
 * 提供商品保存、商品列表、商品详情、辅助属性维度与属性值的强类型统一调用
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaterialApplication {

    /**
     * 商品的基础资料类型编码（《基础资料及业务单据类型》文档：商品 = bd_material）
     */
    private static final String MATERIAL_ENTITY_NUMBER = "bd_material";

    private final KingdeeSdkClient sdkClient;

    /**
     * 商品保存 (新增 / 修改)
     *
     * @param config 金蝶租户凭证配置
     * @param params 商品保存请求体 (id 为空代表新增，不为空代表更新)
     * @return 保存结果 (ids 与 id_number_map)
     */
    public MaterialSaveData saveMaterial(KingdeeConfig config, MaterialSaveParams params) {
        MaterialSaveRequest request = new MaterialSaveRequest(params);
        MaterialSaveResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 保存商品失败: name={}, err={}", params != null ? params.getName() : null, desc);
            throw new BizException("保存金蝶商品失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 分页查询商品物料列表
     */
    public MaterialListData getMaterialList(KingdeeConfig config, MaterialListParams params) {
        MaterialListRequest request = new MaterialListRequest(params);
        MaterialListResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 查询商品列表失败: {}", desc);
            throw new BizException("查询金蝶商品列表失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 查询商品物料详情 (含辅助属性组合 aux_entity、图片等)
     *
     * @param id     商品内码ID
     * @param number 商品编码
     */
    public MaterialDetailData getMaterialDetail(KingdeeConfig config, String id, String number) {
        MaterialDetailRequest request = new MaterialDetailRequest(id, number);
        MaterialDetailResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 查询商品详情失败: id={}, number={}, err={}", id, number, desc);
            throw new BizException("查询金蝶商品详情失败: " + desc);
        }
        return response.getData();
    }

    public MaterialDetailData getMaterialDetail(KingdeeConfig config, String id) {
        return getMaterialDetail(config, id, null);
    }

    /**
     * 商品审核（通用批量操作）
     *
     * @param ids 商品内码 ID 集合
     * @return 操作结果 (ids)
     */
    public CommonOperateData auditMaterial(KingdeeConfig config, List<String> ids) {
        return commonOperateMaterial(config, CommonOperateParams.OPERATE_AUDIT, ids);
    }

    /**
     * 商品反审核（通用批量操作）
     *
     * @param ids 商品内码 ID 集合
     * @return 操作结果 (ids)
     */
    public CommonOperateData unAuditMaterial(KingdeeConfig config, List<String> ids) {
        return commonOperateMaterial(config, CommonOperateParams.OPERATE_UNAUDIT, ids);
    }

    private CommonOperateData commonOperateMaterial(KingdeeConfig config, String operateType, List<String> ids) {
        CommonOperateParams params = CommonOperateParams.builder()
                .entityNumber(MATERIAL_ENTITY_NUMBER)
                .ids(ids)
                .operateType(operateType)
                .build();
        CommonOperateRequest request = new CommonOperateRequest(params);
        CommonOperateResponse response = sdkClient.execute(config, request);
        if (response == null || !response.isSuccess()) {
            String desc = response != null ? response.getErrorDescription() : "金蝶未返回数据";
            log.error("[Kingdee SDK] 商品通用操作失败: operateType={}, ids={}, err={}", operateType, ids, desc);
            throw new BizException("金蝶商品" + ("audit".equals(operateType) ? "审核" : "反审核") + "失败: " + desc);
        }
        return response.getData();
    }

    /**
     * 查询所有辅助属性维度 (如 颜色、尺码等维度列表)
     */
    public List<AuxTypeListRow> listAuxTypes(KingdeeConfig config) {
        List<AuxTypeListRow> list = new ArrayList<>();
        int page = 1;
        int pageSize = 100;
        while (true) {
            AuxTypeListRequest request = new AuxTypeListRequest(page, pageSize);
            AuxTypeListResponse response = sdkClient.execute(config, request);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                break;
            }
            List<AuxTypeListRow> rows = response.getData().getRows();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            list.addAll(rows);
            Long total = response.getData().getTotal();
            if (rows.size() < pageSize || (total != null && (long) page * pageSize >= total)) {
                break;
            }
            page++;
        }
        return list;
    }

    /**
     * 按维度 ID 查询辅助属性具体取值列表 (如 颜色下的：红色、白色；尺码下的：S、M、L、XL)
     *
     * @param typeId 辅助属性维度 ID
     */
    public List<AuxValueListRow> listAuxValues(KingdeeConfig config, String typeId) {
        List<AuxValueListRow> list = new ArrayList<>();
        int page = 1;
        int pageSize = 100;
        while (true) {
            AuxValueListRequest request = new AuxValueListRequest(typeId, page, pageSize);
            AuxValueListResponse response = sdkClient.execute(config, request);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                break;
            }
            List<AuxValueListRow> rows = response.getData().getRows();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            list.addAll(rows);
            Long total = response.getData().getTotal();
            if (rows.size() < pageSize || (total != null && (long) page * pageSize >= total)) {
                break;
            }
            page++;
        }
        return list;
    }
}
