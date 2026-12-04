package com.ybb.mes.adapter.kingdee.sdk.constant;

/**
 * 金蝶云 OpenAPI 接口路径常量池
 * 杜绝在业务代码中直接硬编码拼接字符串路径
 */
public final class ApiConstants {

    private ApiConstants() {
    }

    /**
     * 成功响应状态码
     */
    public static final int SUCCESS_CODE = 200;

    /**
     * 默认开放平台网关主机
     */
    public static final String DEFAULT_GATEWAY = "https://api.kingdee.com";

    // ==================== 认证授权 ====================
    /**
     * 获取应用访问令牌 (app-token)
     */
    public static final String ACCESS_TOKEN_PATH = "/jdyconnector/app_management/kingdee_auth_token";

    /**
     * 主动获取授权（推送最新密钥）
     */
    public static final String PUSH_APP_AUTHORIZE_PATH = "/jdyconnector/app_management/push_app_authorize";

    // ==================== 基础资料 / BOM 单 ====================
    /**
     * BOM 单列表查询 API
     */
    public static final String BOM_LIST_PATH = "/jdy/v2/bd/bom";

    /**
     * BOM 单详情查询 API
     */
    public static final String BOM_DETAIL_PATH = "/jdy/v2/bd/bom_detail";

    /**
     * 按成衣产品反查 BOM 单 API
     */
    public static final String BOM_QUERY_BY_PRODUCT_PATH = "/jdy/v2/bd/bom_query";

    /**
     * BOM 单保存 / 引入 API
     */
    public static final String BOM_SAVE_PATH = "/jdy/v2/bd/bom";

    // ==================== 物料与即时库存 ====================
    /**
     * 物料商品列表查询
     */
    public static final String MATERIAL_LIST_PATH = "/jdy/v2/bd/material";

    /**
     * 商品保存（新增 / 修改）API
     */
    public static final String MATERIAL_SAVE_PATH = "/jdy/v2/bd/material";

    /**
     * 物料商品详情查询（含辅助属性组合、图片、附件）
     */
    public static final String MATERIAL_DETAIL_PATH = "/jdy/v2/bd/material_detail";

    /**
     * 商品类别列表查询
     */
    public static final String MATERIAL_GROUP_PATH = "/jdy/v2/bd/material_group";

    /**
     * 辅助属性维度列表查询
     */
    public static final String AUX_TYPE_PATH = "/jdy/v2/bd/aux_type";

    /**
     * 辅助属性值列表查询
     */
    public static final String AUX_ATTRIBUTE_PATH = "/jdy/v2/bd/aux_attribute";

    /**
     * 计量单位详情查询（物料仅返回单位 ID，需要用该接口换取名称）
     */
    public static final String MEASURE_UNIT_DETAIL_PATH = "/jdy/v2/bd/measure_unit_detail";

    /**
     * 即时库存明细查询
     */
    public static final String INV_INVENTORY_IMS_PATH = "/jdy/v2/inv/inv_inventory_ims";

    // ==================== 系统通用 ====================
    /**
     * 通用批量操作（审核 / 反审核 / 作废等）
     */
    public static final String COMMON_OPERATE_PATH = "/jdy/v2/sys/common_operate";

    /**
     * 第三方消息外推
     */
    public static final String OUTSIDE_MSG_PATH = "/jdy/v2/sys/outside_msg";

    // ==================== 生产工单 ====================
    /**
     * 生产任务单列表
     */
    public static final String MO_TASK_LIST_PATH = "/jdy/v2/pm/mo_taskbill";

    /**
     * 生产任务单详情（含商品分录）
     */
    public static final String MO_TASK_DETAIL_PATH = "/jdy/v2/pm/mo_taskbill_detail";

    // ==================== 销售订单 ====================
    /**
     * 销售订单列表查询（可按 search 模糊匹配订单号）
     */
    public static final String SAL_ORDER_LIST_PATH = "/jdy/v2/scm/sal_order";

    /**
     * 销售订单详情（含商品分录），id 与 number 二选一
     */
    public static final String SAL_ORDER_DETAIL_PATH = "/jdy/v2/scm/sal_order_detail";

    /**
     * 统一网关地址解析：空白时用默认网关，并去掉末尾斜杠。
     */
    public static String resolveGateway(String serverUrl) {
        if (serverUrl == null || serverUrl.isBlank()) {
            return DEFAULT_GATEWAY;
        }
        return serverUrl.replaceAll("/+$", "");
    }
}
