package com.ybb.mes.admin.kingdee.mock;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 金蝶云星辰开放平台「模拟网关」——制衣厂演示账套。
 *
 * <p>用途：在没有真实金蝶账套 / 不方便连公网开放平台时，完整演示
 * 「模拟登录换取 app-token → 同步授权 → 商品档案 → BOM 用料 → 计量单位 → 即时库存」链路。
 *
 * <p><b>接入方式（业务代码零改动）</b>：
 * 把租户 kd_config.server_url 填成 {@code http://127.0.0.1:8088/mock/kingdee}。
 * KdCredentialProvider -> SdkConfigAdapter 会把 serverUrl 原样透传给
 * KingdeeSdkClient / KingdeeApiClient / KingdeeAuthService，所有请求会打到本 Controller，
 * 返回的是 {@link GarmentMockData} 中的制衣厂数据。
 * 前端「租户管理 → 金蝶配置 → 测试连接」即等价于一次模拟登录。
 *
 * <p><b>为什么路径不带 /api</b>：WebMvcConfig 的登录拦截器只挂 {@code /api/**}，
 * 金蝶 SDK 发起的 HTTP 请求不带 JWT，因此 mock 网关必须挂在 /mock/kingdee 下天然放行。
 * 同时该路径与真实业务接口完全隔离，不会和任何现有 Controller 冲突。
 *
 * <p><b>开关</b>：默认开启（matchIfMissing=true），生产可加
 * {@code ybb.kingdee.mock.enabled=false} 关闭，关闭后这些路径直接 404。
 *
 * <p><b>安全说明</b>：本 Controller 只读、返回的全是静态假数据，不写库、不读配置、
 * 不访问任何外部服务；不提供任何真实密钥。
 */
@Slf4j
@RestController
@RequestMapping("/mock/kingdee")
@ConditionalOnProperty(prefix = "ybb.kingdee.mock", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class KingdeeMockGatewayController {

    private static final String TOKEN_PATH = "/jdyconnector/app_management/kingdee_auth_token";
    private static final String SYNC_AUTH_PATH = "/jdyconnector/app_management/push_app_authorize";

    // ================================================================== 演示辅助接口

    /**
     * 模拟登录金蝶开放平台。
     *
     * <p>请求示例：{@code POST /mock/kingdee/login}
     * body：{"clientId":"205022","appKey":"demo_garment_app_key","appSecret":"demo_garment_app_secret"}
     * 留空 body 时默认使用演示账号。appKey / appSecret 传错会返回明确的登录失败。
     */
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> req = body == null ? Collections.emptyMap() : body;
        String clientId = text(req.get("clientId"));
        String appKey = text(req.get("appKey"));
        String appSecret = text(req.get("appSecret"));

        boolean usedDefault = appKey.isEmpty() && appSecret.isEmpty();
        if (!appKey.isEmpty() && !GarmentMockData.APP_KEY.equals(appKey)) {
            return fail(30002, "登录失败：授权Key(appKey) 不正确，演示账套请使用 " + GarmentMockData.APP_KEY);
        }
        if (!appSecret.isEmpty() && !GarmentMockData.APP_SECRET.equals(appSecret)) {
            return fail(30003, "登录失败：授权密钥(appSecret) 不正确");
        }
        if (!clientId.isEmpty() && !GarmentMockData.CLIENT_ID.equals(clientId)) {
            return fail(30004, "登录失败：应用ID(clientId) 不正确");
        }

        Map<String, Object> data = GarmentMockData.row(
                "login", true,
                "loginMode", usedDefault ? "default-demo-account" : "credentials",
                "app-token", GarmentMockData.MOCK_TOKEN,
                "app_token", GarmentMockData.MOCK_TOKEN,
                "expire", 7200,
                "expire_in", 86400,
                "account", GarmentMockData.accountInfo(),
                "credentials", GarmentMockData.row(
                        "clientId", GarmentMockData.CLIENT_ID,
                        "appKey", GarmentMockData.APP_KEY,
                        "appSecret", GarmentMockData.APP_SECRET,
                        "signSecret", GarmentMockData.SIGN_SECRET),
                "gatewayUrl", GarmentMockData.GATEWAY_URL,
                "summary", GarmentMockData.summary(),
                "apis", supportedApis()
        );
        log.info("[金蝶模拟登录] 成功：company={}, account={}",
                GarmentMockData.COMPANY_NAME, GarmentMockData.ACCOUNT_NAME);
        return ok(data);
    }

    /** 返回可直接填入「租户金蝶配置」表单的演示参数 */
    @GetMapping("/demo-config")
    public Map<String, Object> demoConfig() {
        return ok(GarmentMockData.demoConfig());
    }

    /** 返回整套制衣厂演示数据总览，便于验收 / 给客户演示 */
    @GetMapping("/demo-data")
    public Map<String, Object> demoData() {
        Map<String, Object> data = GarmentMockData.row(
                "summary", GarmentMockData.summary(),
                "account", GarmentMockData.accountInfo(),
                "measureUnits", GarmentMockData.UNITS,
                "categories", GarmentMockData.CATEGORIES,
                "auxTypes", GarmentMockData.AUX_TYPES,
                "auxValues", GarmentMockData.AUX_VALUES,
                "warehouses", GarmentMockData.STOCKS,
                "materials", GarmentMockData.PRODUCTS,
                "boms", GarmentMockData.BOMS,
                "bomDetails", GarmentMockData.BOM_DETAILS,
                "inventory", GarmentMockData.INVENTORY,
                "moTasks", GarmentMockData.MO_TASKS
        );
        return ok(data);
    }

    // ================================================================== 认证授权（金蝶原生路径）

    /**
     * 换取 app-token（模拟登录态）。
     *
     * <p>同时兼容三条调用链：
     * <ul>
     *     <li>KingdeeAuthService.fetchToken：GET + app_key/app_signature，读 errcode + data["app-token"]；</li>
     *     <li>KingdeeSdkClient.getOrRefreshToken：GET + app_key/app_signature，读 data["app-token"] + expire；</li>
     *     <li>AuthApplication.requestToken：POST + JSON body，读 code + data["app_token"] + expire_in。</li>
     * </ul>
     */
    @RequestMapping(value = TOKEN_PATH, method = {RequestMethod.GET, RequestMethod.POST})
    public Map<String, Object> token(@RequestParam Map<String, String> params,
                                     @RequestHeader(value = "X-Api-ClientID", required = false) String clientId,
                                     @RequestBody(required = false) String body) {
        String appKey = params.getOrDefault("app_key", "");
        String signature = params.getOrDefault("app_signature", "");
        if (appKey.isEmpty() && body != null && !body.isBlank()) {
            appKey = extractJsonString(body, "app_key");
        }
        if (clientId != null && !clientId.isBlank()
                && !GarmentMockData.CLIENT_ID.equals(clientId.trim())) {
            return fail(30001, "应用ID无效：演示账套 clientId=" + GarmentMockData.CLIENT_ID);
        }
        // 演示网关不校验签名值，只要求带上了应用身份；避免真实密钥算法差异挡住演示链路
        if (appKey.isBlank() && signature.isBlank()) {
            return fail(30002, "缺少应用凭据：请先调用 /mock/kingdee/login 或在配置页填写授权Key");
        }
        log.info("[金蝶模拟网关] 换取 app-token 成功，clientId={}", clientId);
        return ok(GarmentMockData.row(
                "app-token", GarmentMockData.MOCK_TOKEN,
                "app_token", GarmentMockData.MOCK_TOKEN,
                "expire", 7200,
                "expire_in", 86400,
                "account_id", GarmentMockData.ACCOUNT_ID,
                "account_name", GarmentMockData.ACCOUNT_NAME
        ));
    }

    /**
     * 主动获取授权（同步授权）。
     *
     * <p>返回的 appKey / appSecret / domain 与演示配置完全一致，
     * KingdeeAuthService.applyAuthorizeRow 会判定 changed=false，不会覆盖库中已保存的密钥。
     */
    @PostMapping(SYNC_AUTH_PATH)
    public Map<String, Object> pushAppAuthorize(@RequestParam Map<String, String> params) {
        log.info("[金蝶模拟网关] 同步授权，outerInstanceId={}", params.get("outerInstanceId"));
        Map<String, Object> row = GarmentMockData.row(
                "status", 1,
                "appKey", GarmentMockData.APP_KEY,
                "appSecret", GarmentMockData.APP_SECRET,
                "domain", GarmentMockData.DOMAIN,
                "accountId", GarmentMockData.ACCOUNT_ID,
                "accountName", GarmentMockData.ACCOUNT_NAME,
                "agreementCompanyName", GarmentMockData.COMPANY_NAME,
                "instanceExpiresTime", System.currentTimeMillis() + 365L * 24 * 3600 * 1000
        );
        return ok(Collections.singletonList(row));
    }

    // ================================================================== 基础资料 / BOM

    /** BOM 单列表 */
    @GetMapping("/jdy/v2/bd/bom")
    public Map<String, Object> bomList(@RequestParam Map<String, String> params) {
        String keyword = firstText(params, "search", "number", "product_name", "product_id", "id");
        List<Map<String, Object>> rows = filter(GarmentMockData.BOMS, keyword,
                "number", "product_name", "product_number", "product_id", "id");
        return ok(page(rows, params));
    }

    /** BOM 单详情（id 与 number 二选一） */
    @GetMapping("/jdy/v2/bd/bom_detail")
    public Map<String, Object> bomDetail(@RequestParam Map<String, String> params) {
        String id = firstText(params, "id");
        String number = firstText(params, "number");
        Map<String, Object> detail = null;
        for (Map<String, Object> d : GarmentMockData.BOM_DETAILS.values()) {
            boolean byId = !id.isEmpty() && id.equals(d.get("id"));
            boolean byNumber = !number.isEmpty() && number.equals(d.get("number"));
            if (byId || byNumber) {
                detail = d;
                break;
            }
        }
        if (detail == null && id.isEmpty() && number.isEmpty()) {
            detail = GarmentMockData.BOM_DETAILS.values().iterator().next();
        }
        if (detail == null) {
            return fail(40004, "未找到 BOM 单：id=" + id + ", number=" + number);
        }
        return ok(detail);
    }

    /** 按成衣产品反查 BOM */
    @GetMapping("/jdy/v2/bd/bom_query")
    public Map<String, Object> bomQuery(@RequestParam Map<String, String> params) {
        String materialId = firstText(params, "material_id", "product_id", "id");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> b : GarmentMockData.BOMS) {
            if (!materialId.isEmpty() && !materialId.equals(b.get("product_id"))
                    && !materialId.equals(b.get("product_number"))) {
                continue;
            }
            rows.add(GarmentMockData.row(
                    "id", b.get("id"), "number", b.get("number"),
                    "version", b.get("version"), "is_default", "1",
                    "enable", "1", "status", "C",
                    "product_id", b.get("product_id"),
                    "product_number", b.get("product_number"),
                    "product_name", b.get("product_name")
            ));
        }
        return ok(page(rows, params));
    }

    /** 商品 / 物料列表 */
    @GetMapping("/jdy/v2/bd/material")
    public Map<String, Object> materialList(@RequestParam Map<String, String> params) {
        String keyword = firstText(params, "search", "number", "name", "id");
        List<Map<String, Object>> rows = filter(GarmentMockData.PRODUCTS, keyword,
                "number", "name", "model", "id");
        String parentId = firstText(params, "parent_id");
        if (!parentId.isEmpty()) {
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> r : rows) {
                if (parentId.equals(r.get("parent_id"))) {
                    filtered.add(r);
                }
            }
            rows = filtered;
        }
        return ok(page(rows, params));
    }

    /** 商品详情（辅助属性组合、图片、附件） */
    @GetMapping("/jdy/v2/bd/material_detail")
    public Map<String, Object> materialDetail(@RequestParam Map<String, String> params) {
        String id = firstText(params, "id");
        Map<String, Object> detail = GarmentMockData.PRODUCT_DETAILS.get(id);
        if (detail == null) {
            Map<String, Object> product = GarmentMockData.PRODUCT_INDEX.get(id);
            if (product == null) {
                return fail(40004, "未找到商品：id=" + id);
            }
            detail = GarmentMockData.row(
                    "id", id, "number", product.get("number"), "name", product.get("name"),
                    "is_show_aux_barcode", 0,
                    "aux_entity", Collections.emptyList(),
                    "images", Collections.emptyList(),
                    "attachments_url", Collections.emptyList()
            );
        }
        return ok(detail);
    }

    /** 商品类别 */
    @GetMapping("/jdy/v2/bd/material_group")
    public Map<String, Object> materialGroup(@RequestParam Map<String, String> params) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> c : GarmentMockData.CATEGORIES) {
            rows.add(GarmentMockData.row(
                    "id", c.get("id"), "number", c.get("number"), "name", c.get("name"),
                    "parent_id", c.get("parent_id"), "level", c.get("level"),
                    "is_leaf", c.get("is_leaf"), "enable", 1, "modify_time", "2026-09-08 09:12:30"
            ));
        }
        return ok(page(rows, params));
    }

    /** 辅助属性维度 */
    @GetMapping("/jdy/v2/bd/aux_type")
    public Map<String, Object> auxType(@RequestParam Map<String, String> params) {
        return ok(page(new ArrayList<>(GarmentMockData.AUX_TYPES), params));
    }

    /** 辅助属性值 */
    @GetMapping("/jdy/v2/bd/aux_attribute")
    public Map<String, Object> auxAttribute(@RequestParam Map<String, String> params) {
        return ok(page(new ArrayList<>(GarmentMockData.AUX_VALUES), params));
    }

    /**
     * 计量单位详情（物料/BOM 只返回单位 ID，业务层用此接口换名称）。
     * 例如 id=7 -> 千克，正好覆盖之前线上 material_unit_name=7 的场景。
     */
    @GetMapping("/jdy/v2/bd/measure_unit_detail")
    public Map<String, Object> measureUnitDetail(@RequestParam Map<String, String> params) {
        String id = firstText(params, "id");
        String number = firstText(params, "number");
        Map<String, Object> detail = GarmentMockData.unitDetail(id, number);
        if (detail == null) {
            return fail(40004, "未找到计量单位：id=" + id + ", number=" + number);
        }
        return ok(detail);
    }

    // ================================================================== 即时库存

    /** 即时库存明细 */
    @GetMapping("/jdy/v2/inv/inv_inventory_ims")
    public Map<String, Object> inventory(@RequestParam Map<String, String> params) {
        String materialId = firstText(params, "material_id");
        String stockId = firstText(params, "stock_id");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : GarmentMockData.INVENTORY) {
            if (!materialId.isEmpty() && !materialId.equals(r.get("material_id"))) {
                continue;
            }
            if (!stockId.isEmpty() && !stockId.equals(r.get("stock_id"))) {
                continue;
            }
            rows.add(r);
        }
        return ok(page(rows, params));
    }

    // ================================================================== 生产工单

    /** 生产任务单列表（裁剪 10 / 缝制 40 / 整烫包装 80） */
    @GetMapping("/jdy/v2/pm/mo_task")
    public Map<String, Object> moTaskList(@RequestParam Map<String, String> params) {
        String keyword = firstText(params, "search", "number", "product_id", "order_no", "id");
        List<Map<String, Object>> rows = filter(GarmentMockData.MO_TASKS, keyword,
                "number", "product_number", "product_name", "order_no", "id");
        String sectId = firstText(params, "sectid");
        if (!sectId.isEmpty()) {
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> r : rows) {
                if (sectId.equals(r.get("sectid"))) {
                    filtered.add(r);
                }
            }
            rows = filtered;
        }
        return ok(page(rows, params));
    }

    /** 生产任务单详情（工段、工序路线、领料明细） */
    @GetMapping("/jdy/v2/pm/mo_task_detail")
    public Map<String, Object> moTaskDetail(@RequestParam Map<String, String> params) {
        String id = firstText(params, "id");
        String number = firstText(params, "number");
        Map<String, Object> found = null;
        for (Map<String, Object> t : GarmentMockData.MO_TASKS) {
            if ((!id.isEmpty() && id.equals(t.get("id")))
                    || (!number.isEmpty() && number.equals(t.get("number")))) {
                found = t;
                break;
            }
        }
        if (found == null && id.isEmpty() && number.isEmpty()) {
            found = GarmentMockData.MO_TASKS.get(0);
        }
        if (found == null) {
            return fail(40004, "未找到生产任务单：id=" + id + ", number=" + number);
        }

        Object issueItems = Collections.emptyList();
        for (Map<String, Object> b : GarmentMockData.BOMS) {
            if (found.get("product_id").equals(b.get("product_id"))) {
                Map<String, Object> bom = GarmentMockData.BOM_DETAILS.get(b.get("id"));
                if (bom != null) {
                    issueItems = bom.get("material_entity");
                }
                break;
            }
        }

        Map<String, Object> detail = new LinkedHashMap<>(found);
        detail.put("material_entity", issueItems);
        detail.put("process_entity", Arrays.asList(
                GarmentMockData.row("seq", 1, "name", "拉布 / 裁剪", "sectid", "10"),
                GarmentMockData.row("seq", 2, "name", "车缝 / 合缝", "sectid", "40"),
                GarmentMockData.row("seq", 3, "name", "中烫 / 整烫", "sectid", "80"),
                GarmentMockData.row("seq", 4, "name", "成衣质检", "sectid", "80"),
                GarmentMockData.row("seq", 5, "name", "包装入箱", "sectid", "80")
        ));
        return ok(detail);
    }

    // ================================================================== 内部工具

    private static Map<String, Object> ok(Object data) {
        return GarmentMockData.row(
                "errcode", 0,
                "code", 200,
                "description", "success",
                "msg", "success",
                "data", data
        );
    }

    private static Map<String, Object> fail(int errcode, String description) {
        return GarmentMockData.row(
                "errcode", errcode,
                "code", errcode,
                "description", description,
                "msg", description,
                "data", null
        );
    }

    /** 构造分页 data，同时兼容 snake_case 与 camelCase 两套字段 */
    private static Map<String, Object> page(List<Map<String, Object>> rows, Map<String, String> params) {
        int pageNo = parseInt(firstText(params, "page"), 1);
        int pageSize = parseInt(firstText(params, "page_size", "pageSize"), 20);
        if (pageNo < 1) {
            pageNo = 1;
        }
        if (pageSize < 1) {
            pageSize = 20;
        }
        int from = Math.min((pageNo - 1) * pageSize, rows.size());
        int to = Math.min(from + pageSize, rows.size());
        List<Map<String, Object>> slice = new ArrayList<>(rows.subList(from, to));
        int totalPage = (rows.size() + pageSize - 1) / pageSize;
        return GarmentMockData.row(
                "page", pageNo,
                "page_size", pageSize, "pageSize", pageSize,
                "total", rows.size(), "total_count", rows.size(),
                "count", String.valueOf(rows.size()),
                "currentPageSize", slice.size(), "current_page_size", slice.size(),
                "page_count", totalPage, "totalPage", totalPage,
                "rows", slice
        );
    }

    private static List<Map<String, Object>> filter(List<Map<String, Object>> source,
                                                    String keyword, String... fields) {
        if (keyword == null || keyword.isEmpty()) {
            return new ArrayList<>(source);
        }
        String lower = keyword.toLowerCase();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : source) {
            for (String field : fields) {
                Object v = item.get(field);
                if (v != null && String.valueOf(v).toLowerCase().contains(lower)) {
                    rows.add(item);
                    break;
                }
            }
        }
        return rows;
    }

    private static String firstText(Map<String, String> params, String... keys) {
        for (String key : keys) {
            String v = params.get(key);
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static int parseInt(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 极简 JSON 字符串取值，避免为了一个字段引入额外依赖 */
    private static String extractJsonString(String body, String key) {
        String needle = "\"" + key + "\"";
        int at = body.indexOf(needle);
        if (at < 0) {
            return "";
        }
        int colon = body.indexOf(':', at + needle.length());
        if (colon < 0) {
            return "";
        }
        int quote = body.indexOf('"', colon + 1);
        if (quote < 0) {
            return "";
        }
        int end = body.indexOf('"', quote + 1);
        return end < 0 ? "" : body.substring(quote + 1, end);
    }

    private static List<String> supportedApis() {
        List<String> apis = new ArrayList<>();
        apis.add("GET  /mock/kingdee/jdy/v2/bd/bom");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/bom_detail?id=B001");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/bom_query?material_id=P001");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/material");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/material_detail?id=P001");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/material_group");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/aux_type");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/aux_attribute");
        apis.add("GET  /mock/kingdee/jdy/v2/bd/measure_unit_detail?id=7");
        apis.add("GET  /mock/kingdee/jdy/v2/inv/inv_inventory_ims?material_id=M101");
        apis.add("GET  /mock/kingdee/jdy/v2/pm/mo_task?sectid=40");
        apis.add("GET  /mock/kingdee/jdy/v2/pm/mo_task_detail?id=MO02");
        apis.add("GET  " + TOKEN_PATH);
        apis.add("POST " + SYNC_AUTH_PATH);
        return apis;
    }
}
