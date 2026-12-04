package com.ybb.mes.adapter.kingdee.connector;

import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.adapter.kingdee.sdk.entity.auth.TokenResult;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.detail.BomDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.list.BomListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.bom.search.BomQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryData;
import com.ybb.mes.adapter.kingdee.sdk.entity.inventory.query.InventoryQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.type.AuxTypeListRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueListRow;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.asst.value.AuxValueNameDict;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.detail.MaterialDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.list.MaterialListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.query.MaterialQueryPath;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.detail.MoTaskDetailParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.motask.query.MoTaskQueryParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveData;
import com.ybb.mes.adapter.kingdee.sdk.entity.material.save.MaterialSaveParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.measureunit.detail.MeasureUnitDetailData;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.detail.SalOrderDetailParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.salorder.list.SalOrderListParams;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.message.OutsideMsgRequest;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.operate.CommonOperateData;
import com.ybb.mes.adapter.kingdee.sdk.function.AuthApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.BomApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.InventoryApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.MaterialApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.MaterialQueryApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.MeasureUnitApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.MoTaskApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.SaleOrderApplication;
import com.ybb.mes.adapter.kingdee.sdk.function.SystemApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 金蝶统一连接器 (Kingdee Connector - 纯接口编排，零 DB 依赖)
 *
 * <p>遵循纯 SDK 原则：
 * 1. 本类绝不直连数据库查账套，所有配置均由上层业务方 (租户业务/平台管理) 带入 (KingdeeConfig)；
 * 2. 聚合 BOM、即时库存、授权换取等多个官方 OpenAPI 门面，开箱即用。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KingdeeConnector {

    private final BomApplication bomApplication;
    private final InventoryApplication inventoryApplication;
    private final AuthApplication authApplication;
    private final MeasureUnitApplication measureUnitApplication;
    private final MaterialApplication materialApplication;
    private final MaterialQueryApplication materialQueryApplication;
    private final MoTaskApplication moTaskApplication;
    private final SaleOrderApplication saleOrderApplication;
    private final SystemApplication systemApplication;

    /**
     * 获取指定配置的 BOM 领域操作门面
     *
     * @param config 租户金蝶凭证配置 (由上层业务带入)
     */
    public BomOperations bom(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new BomOperations(bomApplication, config);
    }

    /**
     * 获取指定配置的即时库存领域操作门面
     *
     * @param config 租户金蝶凭证配置 (由上层业务带入)
     */
    public InventoryOperations inventory(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new InventoryOperations(inventoryApplication, config);
    }

    /**
     * 获取计量单位领域操作门面
     *
     * @param config 租户金蝶凭证配置 (由上层业务带入)
     */
    public MeasureUnitOperations measureUnit(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new MeasureUnitOperations(measureUnitApplication, config);
    }

    /**
     * 获取指定配置的商品物料与辅助属性领域门面
     *
     * @param config 租户金蝶凭证配置
     */
    public MaterialOperations material(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new MaterialOperations(materialApplication, config);
    }

    /**
     * 获取商品档案 JSON 兼容查询门面（商品同步链路使用）
     */
    public MaterialQueryOperations materialQuery(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new MaterialQueryOperations(materialQueryApplication, config);
    }

    /**
     * 获取生产任务单查询门面
     */
    public MoTaskOperations moTask(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new MoTaskOperations(moTaskApplication, config);
    }

    /**
     * 获取销售订单查询门面
     */
    public SaleOrderOperations saleOrder(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new SaleOrderOperations(saleOrderApplication, config);
    }

    /**
     * 获取系统通用能力门面（第三方消息外推等）
     */
    public SystemOperations system(KingdeeConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("KingdeeConfig 不能为空，请由上层业务注入对应租户配置");
        }
        return new SystemOperations(systemApplication, config);
    }

    /**
     * 获取授权交互门面 (请求 Token、主动获取授权，纯接口调用)
     */
    public AuthOperations auth() {
        return new AuthOperations(authApplication);
    }

    // =================================== 操作门面包装类 ===================================

    /**
     * BOM 领域操作门面
     */
    public static class BomOperations {
        private final BomApplication bomApplication;
        private final KingdeeConfig config;

        public BomOperations(BomApplication bomApplication, KingdeeConfig config) {
            this.bomApplication = bomApplication;
            this.config = config;
        }

        public BomListData list(BomListParams params) {
            return bomApplication.getBomList(config, params);
        }

        public BomDetailData getDetail(String id, String number) {
            return bomApplication.getBomDetail(config, id, number);
        }

        public BomQueryData queryByProduct(String materialId) {
            return bomApplication.queryByProduct(config, materialId);
        }
    }

    /**
     * 即时库存领域操作门面
     */
    public static class InventoryOperations {
        private final InventoryApplication inventoryApplication;
        private final KingdeeConfig config;

        public InventoryOperations(InventoryApplication inventoryApplication, KingdeeConfig config) {
            this.inventoryApplication = inventoryApplication;
            this.config = config;
        }

        /**
         * 强类型分页/条件查询即时库存明细清单
         */
        public InventoryQueryData query(InventoryQueryParams params) {
            return inventoryApplication.queryInventory(config, params);
        }

        /**
         * 快速获取单个物料可用库存总数 (Fail-Open 安全设计)
         */
        public BigDecimal getValidQty(String materialId) {
            return inventoryApplication.getMaterialValidQty(config, materialId);
        }
    }

    /**
     * 计量单位领域操作门面
     */
    public static class MeasureUnitOperations {
        private final MeasureUnitApplication measureUnitApplication;
        private final KingdeeConfig config;

        public MeasureUnitOperations(MeasureUnitApplication measureUnitApplication, KingdeeConfig config) {
            this.measureUnitApplication = measureUnitApplication;
            this.config = config;
        }

        /**
         * 查询计量单位详情（id 与 number 二选一）
         */
        public MeasureUnitDetailData getDetail(String id, String number) {
            return measureUnitApplication.getDetail(config, id, number);
        }

        /**
         * 按单位 ID 换取名称（带缓存，失败返回 null）
         */
        public String getName(String unitId) {
            return measureUnitApplication.getName(config, unitId);
        }
    }

    /**
     * 商品档案 JSON 兼容查询门面
     */
    public static class MaterialQueryOperations {
        private final MaterialQueryApplication app;
        private final KingdeeConfig config;

        public MaterialQueryOperations(MaterialQueryApplication app, KingdeeConfig config) {
            this.app = app;
            this.config = config;
        }

        public JSONObject get(MaterialQueryPath api, MaterialQueryParams params) {
            return app.get(config, api, params);
        }
    }

    /**
     * 生产任务单操作门面
     */
    public static class MoTaskOperations {
        private final MoTaskApplication app;
        private final KingdeeConfig config;

        public MoTaskOperations(MoTaskApplication app, KingdeeConfig config) {
            this.app = app;
            this.config = config;
        }

        public JSONObject query(MoTaskQueryParams params) {
            return app.query(config, params);
        }

        public JSONObject detail(String id) {
            return app.detail(config, MoTaskDetailParams.builder().id(id).build());
        }
    }

    /**
     * 销售订单操作门面
     */
    public static class SaleOrderOperations {
        private final SaleOrderApplication app;
        private final KingdeeConfig config;

        public SaleOrderOperations(SaleOrderApplication app, KingdeeConfig config) {
            this.app = app;
            this.config = config;
        }

        public JSONObject detail(String id) {
            return app.detail(config, SalOrderDetailParams.builder().id(id).build());
        }

        public JSONObject query(String billNo, int page, int pageSize) {
            return app.query(config, SalOrderListParams.builder()
                    .billNo(billNo)
                    .page(page)
                    .pageSize(pageSize)
                    .build());
        }
    }

    /**
     * 系统通用能力操作门面
     */
    public static class SystemOperations {
        private final SystemApplication systemApplication;
        private final KingdeeConfig config;

        public SystemOperations(SystemApplication systemApplication, KingdeeConfig config) {
            this.systemApplication = systemApplication;
            this.config = config;
        }

        public JSONObject sendOutsideMsg(OutsideMsgRequest request) {
            return systemApplication.sendOutsideMsg(config, request);
        }
    }

    /**
     * 授权接口操作门面
     */
    public static class AuthOperations {
        private final AuthApplication authApplication;

        public AuthOperations(AuthApplication authApplication) {
            this.authApplication = authApplication;
        }

        /**
         * 纯接口请求换取 app-token (由上层业务根据结果决定落库与否)
         */
        public TokenResult requestToken(KingdeeConfig config) {
            return authApplication.requestToken(config);
        }

        /**
         * 按 GET + app_key/app_signature 纯接口刷新 app-token。
         * 业务层拿到结果后自行决定加密落库。
         */
        public TokenResult refreshToken(KingdeeConfig config) {
            return authApplication.refreshToken(config);
        }

        /**
         * 纯接口发起主动获取授权 (推送最新密钥)
         */
        public JSONObject pushAuthorize(KingdeeConfig config, String outerInstanceId) {
            return authApplication.pushAppAuthorize(config, outerInstanceId);
        }
    }

    /**
     * 商品物料与辅助属性领域操作封装
     */
    public record MaterialOperations(MaterialApplication app, KingdeeConfig config) {

        /**
         * 商品保存 (新增 / 修改，id 为空代表新增)
         */
        public MaterialSaveData save(MaterialSaveParams params) {
            return app.saveMaterial(config, params);
        }

        public MaterialListData getList(MaterialListParams params) {
            return app.getMaterialList(config, params);
        }

        public MaterialDetailData getDetail(String id, String number) {
            return app.getMaterialDetail(config, id, number);
        }

        public MaterialDetailData getDetail(String id) {
            return app.getMaterialDetail(config, id);
        }

        public List<AuxTypeListRow> listAuxTypes() {
            return app.listAuxTypes(config);
        }

        public List<AuxValueListRow> listAuxValues(String typeId) {
            return app.listAuxValues(config, typeId);
        }

        /**
         * 获取辅助属性取值名称字典 (如 2609616338661937152 -> 红色)
         */
        public AuxValueNameDict getAuxValueNameDict() {
            return new AuxValueNameDict(app.listAuxValues(config, null));
        }

        /**
         * 商品审核
         */
        public CommonOperateData audit(List<String> ids) {
            return app.auditMaterial(config, ids);
        }

        /**
         * 商品反审核
         */
        public CommonOperateData unAudit(List<String> ids) {
            return app.unAuditMaterial(config, ids);
        }
    }
}
