package com.ybb.mes.admin.kingdee.mock;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 制衣厂演示数据集（模拟金蝶云星辰账套）。
 *
 * <p>数据按服装制造企业的真实档案组织：成衣款式、面料 / 里料 / 辅料、
 * 计量单位、商品类别、颜色尺码辅助属性、BOM 用料配方、仓库与即时库存。
 * 全部为只读静态数据，不写库、不联网，仅用于「金蝶模拟登录 / 演示账套」。
 *
 * <p>字段命名严格对齐 ybb-kingdee-adapter 中 SDK 实体的 @JSONField 定义，
 * 保证 KingdeeSdkClient / KingdeeApiClient 能原样反序列化。
 */
public final class GarmentMockData {

    private GarmentMockData() {
    }

    // ==================== 演示账套 / 应用凭据 ====================

    public static final String COMPANY_NAME = "宁波市海曙区华绫制衣有限公司";
    public static final String ACCOUNT_NAME = "华绫制衣 · 2026 秋冬演示账套";
    public static final String ACCOUNT_ID = "ACC-HUALING-2026";
    public static final String OUTER_INSTANCE_ID = "DEMO-GARMENT-2026";
    public static final String CLIENT_ID = "205022";
    public static final String APP_KEY = "demo_garment_app_key";
    public static final String APP_SECRET = "demo_garment_app_secret";
    public static final String SIGN_SECRET = "demo_garment_sign_secret";
    public static final String DOMAIN = "https://tf.jdy.com";
    public static final String GATEWAY_URL = "http://127.0.0.1:8088/mock/kingdee";
    public static final String MOCK_TOKEN = "MOCK-GARMENT-APP-TOKEN-2026AW";

    private static final String CREATE_TIME = "2026-09-08 09:12:30";
    private static final String MODIFY_TIME = "2026-10-21 16:38:05";

    // ==================== 计量单位 ====================

    /** id / number / name / precision */
    public static final List<Map<String, Object>> UNITS = buildUnits();

    private static List<Map<String, Object>> buildUnits() {
        return Arrays.asList(
                row("id", "1", "number", "U-JIAN", "name", "件", "precision", 0),
                row("id", "2", "number", "U-MI", "name", "米", "precision", 2),
                row("id", "3", "number", "U-GE", "name", "个", "precision", 0),
                row("id", "4", "number", "U-LI", "name", "粒", "precision", 0),
                row("id", "5", "number", "U-TIAO", "name", "条", "precision", 0),
                row("id", "6", "number", "U-JUAN", "name", "卷", "precision", 2),
                // 7 对应「千克」，与线上真实账套 base_unit_name=kg 的观察保持一致
                row("id", "7", "number", "U-KG", "name", "千克", "precision", 3),
                row("id", "8", "number", "U-TAO", "name", "套", "precision", 0),
                row("id", "9", "number", "U-MA", "name", "码", "precision", 2),
                row("id", "10", "number", "U-ZHANG", "name", "张", "precision", 0)
        );
    }

    // ==================== 商品类别 ====================

    public static final List<Map<String, Object>> CATEGORIES = Arrays.asList(
            row("id", "C01", "number", "01", "name", "成衣 / 成品", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C02", "number", "02", "name", "面料", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C03", "number", "03", "name", "里料 / 衬布", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C04", "number", "04", "name", "辅料 / 扣件", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C05", "number", "05", "name", "包装材料", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C06", "number", "06", "name", "缝纫耗材", "parent_id", "", "level", 1, "is_leaf", 1),
            row("id", "C07", "number", "07", "name", "半成品 / 裁片", "parent_id", "", "level", 1, "is_leaf", 1)
    );

    // ==================== 辅助属性（颜色 / 尺码） ====================

    public static final List<Map<String, Object>> AUX_TYPES = Arrays.asList(
            row("id", "AT01", "number", "AUX-COLOR", "name", "颜色", "parent_id", "", "enable", 1),
            row("id", "AT02", "number", "AUX-SIZE", "name", "尺码", "parent_id", "", "enable", 1)
    );

    public static final List<Map<String, Object>> AUX_VALUES = Arrays.asList(
            row("id", "AV01", "number", "C-NAVY", "name", "藏青", "group_id", "AT01", "parent", "AT01", "enable", 1),
            row("id", "AV02", "number", "C-WHITE", "name", "本白", "group_id", "AT01", "parent", "AT01", "enable", 1),
            row("id", "AV03", "number", "C-BLACK", "name", "黑色", "group_id", "AT01", "parent", "AT01", "enable", 1),
            row("id", "AV04", "number", "C-CHARCOAL", "name", "炭灰", "group_id", "AT01", "parent", "AT01", "enable", 1),
            row("id", "AV11", "number", "S-S", "name", "S", "group_id", "AT02", "parent", "AT02", "enable", 1),
            row("id", "AV12", "number", "S-M", "name", "M", "group_id", "AT02", "parent", "AT02", "enable", 1),
            row("id", "AV13", "number", "S-L", "name", "L", "group_id", "AT02", "parent", "AT02", "enable", 1),
            row("id", "AV14", "number", "S-XL", "name", "XL", "group_id", "AT02", "parent", "AT02", "enable", 1),
            row("id", "AV15", "number", "S-2XL", "name", "2XL", "group_id", "AT02", "parent", "AT02", "enable", 1),
            row("id", "AV16", "number", "S-3XL", "name", "3XL", "group_id", "AT02", "parent", "AT02", "enable", 1)
    );

    // ==================== 仓库 ====================

    public static final List<Map<String, Object>> STOCKS = Arrays.asList(
            row("id", "WH01", "number", "FAB", "name", "面料仓"),
            row("id", "WH02", "number", "ACC", "name", "辅料仓"),
            row("id", "WH03", "number", "FIN", "name", "成品仓"),
            row("id", "WH04", "number", "CUT", "name", "裁片中转仓")
    );

    // ==================== 商品 / 物料档案 ====================

    /**
     * 4 款成衣 + 6 种面料里料衬布 + 10 种辅料包装，共 20 条商品档案。
     * id / number / name / model / base_unit_id / base_unit_name / parent_id ...
     */
    public static final List<Map<String, Object>> PRODUCTS = buildProducts();

    private static List<Map<String, Object>> buildProducts() {
        List<Map<String, Object>> list = new ArrayList<>();
        // ---- 成衣（父件，启用颜色尺码辅助属性） ----
        list.add(product("P001", "CZ-AW26-001", "男式长袖商务衬衫（藏青）", "40S府绸 / S-3XL", "1", "件",
                "C01", "WH03", 1, "6901000000011"));
        list.add(product("P002", "CZ-AW26-002", "女式通勤连衣裙（炭灰）", "羊毛混纺 / S-XL", "1", "件",
                "C01", "WH03", 1, "6901000000028"));
        list.add(product("P003", "CZ-AW26-018", "休闲直筒西裤（黑色）", "涤棉斜纹 / 28-38", "1", "件",
                "C01", "WH03", 1, "6901000000035"));
        list.add(product("P004", "CZ-AW26-036", "工装夹克（本白）", "精梳棉汗布 / M-3XL", "1", "件",
                "C01", "WH03", 1, "6901000000042"));

        // ---- 面料 / 里料 / 衬布 ----
        list.add(product("M101", "ML-FAB-001", "全棉府绸 40S×40S 133×72", "门幅150cm / 藏青 / 缩水率3%", "2", "米",
                "C02", "WH01", 0, "6902000000017"));
        list.add(product("M102", "ML-FAB-002", "涤棉斜纹布 T/C 65/35 21S", "门幅150cm / 黑色 / 克重210g", "2", "米",
                "C02", "WH01", 0, "6902000000024"));
        list.add(product("M103", "ML-FAB-003", "精梳棉汗布 32S", "克重180g / 本白 / 圆筒", "7", "千克",
                "C02", "WH01", 0, "6902000000031"));
        list.add(product("M104", "ML-FAB-004", "羊毛混纺西装面料 50W/50P", "门幅150cm / 炭灰 / 克重280g", "2", "米",
                "C02", "WH01", 0, "6902000000048"));
        list.add(product("M105", "ML-FAB-005", "涤塔夫里布 190T", "门幅150cm / 黑色", "2", "米",
                "C03", "WH01", 0, "6902000000055"));
        list.add(product("M106", "ML-FAB-006", "无纺粘合衬 PA 20g", "门幅100cm / 本白", "2", "米",
                "C03", "WH01", 0, "6902000000062"));

        // ---- 辅料 / 包装 ----
        list.add(product("M201", "ML-ACC-001", "树脂纽扣 11.5mm 四孔", "藏青 / 门襟扣", "4", "粒",
                "C04", "WH02", 0, "6903000000013"));
        list.add(product("M202", "ML-ACC-002", "树脂备用扣 9mm 两孔", "藏青 / 备用扣", "4", "粒",
                "C04", "WH02", 0, "6903000000020"));
        list.add(product("M203", "ML-ACC-003", "YKK 金属拉链 5# 18cm", "闭尾 / 古铜", "5", "条",
                "C04", "WH02", 0, "6903000000037"));
        list.add(product("M204", "ML-ACC-004", "涤纶缝纫线 40S/2", "5000m/卷 / 本色", "6", "卷",
                "C06", "WH02", 0, "6903000000044"));
        list.add(product("M205", "ML-ACC-005", "松紧带 2.5cm", "黑白 / 50m/盘", "2", "米",
                "C04", "WH02", 0, "6903000000051"));
        list.add(product("M206", "ML-ACC-006", "织唛主标", "华绫 / 4cm×1.5cm", "3", "个",
                "C04", "WH02", 0, "6903000000068"));
        list.add(product("M207", "ML-ACC-007", "吊牌 + 胶针", "含合格证 / 一套", "8", "套",
                "C05", "WH02", 0, "6903000000075"));
        list.add(product("M208", "ML-ACC-008", "OPP 包装胶袋", "30×40cm / 自封", "3", "个",
                "C05", "WH02", 0, "6903000000082"));
        list.add(product("M209", "ML-ACC-009", "五层瓦楞纸箱", "60×40×35cm / 50件装", "3", "个",
                "C05", "WH02", 0, "6903000000099"));
        list.add(product("M210", "ML-ACC-010", "洗水唛", "成分/洗涤说明 / 中英双语", "3", "个",
                "C04", "WH02", 0, "6903000000105"));
        return Collections.unmodifiableList(list);
    }

    private static Map<String, Object> product(String id, String number, String name, String model,
                                               String unitId, String unitName, String categoryId,
                                               String stockId, int asstAttr, String barcode) {
        return row(
                "id", id, "number", number, "name", name, "short_name", name,
                "model", model, "barcode", barcode,
                "base_unit_id", unitId, "base_unit_name", unitName,
                "brand_name", "华绫 HUALING",
                "stock_id", stockId, "stock_name", stockName(stockId),
                "parent_id", categoryId, "parent_name", categoryName(categoryId),
                "parent_number", categoryId.substring(1),
                "check_type", 1, "is_batch", 1, "is_asst_attr", asstAttr,
                "is_pur_inspect", 1, "is_subm_inspect", 0, "is_mo_inspect", 0,
                "is_self_restraint", 0, "is_show_aux_barcode", asstAttr,
                "enable", 1, "modify_time", MODIFY_TIME, "create_time", CREATE_TIME,
                "url", ""
        );
    }

    /** 商品索引（id -> 商品行），供 BOM 明细 / 库存自动带出名称、编码、单位 */
    public static final Map<String, Map<String, Object>> PRODUCT_INDEX = buildProductIndex();

    private static Map<String, Map<String, Object>> buildProductIndex() {
        Map<String, Map<String, Object>> index = new LinkedHashMap<>();
        for (Map<String, Object> p : PRODUCTS) {
            index.put(String.valueOf(p.get("id")), p);
        }
        return Collections.unmodifiableMap(index);
    }

    // ==================== BOM 单 ====================

    /** BOM 列表行（与 BomListRow 字段对齐） */
    public static final List<Map<String, Object>> BOMS = Arrays.asList(
            bomRow("B001", "BOM-AW26-001", "P001", "V1.0"),
            bomRow("B002", "BOM-AW26-002", "P002", "V1.0"),
            bomRow("B003", "BOM-AW26-018", "P003", "V1.2"),
            bomRow("B004", "BOM-AW26-036", "P004", "V1.0")
    );

    private static Map<String, Object> bomRow(String id, String number, String productId, String version) {
        Map<String, Object> p = PRODUCT_INDEX.get(productId);
        return row(
                "id", id, "number", number,
                "product_id", productId,
                "product_number", p.get("number"), "product_name", p.get("name"),
                "product_unit_name", p.get("base_unit_name"),
                "version", version, "status", "C", "enable", "1", "isskip", "0",
                "yield", bd("98.50"),
                "create_time", CREATE_TIME, "modify_time", MODIFY_TIME
        );
    }

    /** BOM 详情（含 material_entity 用料分录），id -> 详情 */
    public static final Map<String, Map<String, Object>> BOM_DETAILS = buildBomDetails();

    private static Map<String, Map<String, Object>> buildBomDetails() {
        Map<String, Map<String, Object>> details = new LinkedHashMap<>();

        // 男式长袖商务衬衫：10 道用料
        List<Map<String, Object>> shirt = new ArrayList<>();
        shirt.add(bomItem(1, "M101", "1.850", "3.00", "大身 / 袖片 / 领面", "40S府绸 门幅150cm 藏青", "主面料，按排版图裁，注意倒顺毛"));
        shirt.add(bomItem(2, "M106", "0.220", "2.00", "领面 / 门襟 / 袖口", "无纺粘合衬 20g", "粘衬温度 135℃，压力 2.5kg"));
        shirt.add(bomItem(3, "M201", "9.000", "1.00", "门襟 / 袖口", "树脂扣 11.5mm 四孔 藏青", "门襟7粒 + 袖口2粒"));
        shirt.add(bomItem(4, "M202", "2.000", "1.00", "备用扣袋", "树脂扣 9mm 两孔 藏青", "随成衣附装备用扣"));
        shirt.add(bomItem(5, "M204", "0.020", "5.00", "全线缝", "40S/2 涤纶线 本色", "含平车 / 包缝 / 锁眼用线"));
        shirt.add(bomItem(6, "M206", "1.000", "0.00", "后领中", "织唛主标 华绫", "居中车缝，误差≤2mm"));
        shirt.add(bomItem(7, "M210", "1.000", "0.00", "左侧缝", "洗水唛 中英双语", "距下摆 10cm"));
        shirt.add(bomItem(8, "M207", "1.000", "0.00", "包装", "吊牌 + 胶针", "含合格证与价位签"));
        shirt.add(bomItem(9, "M208", "1.000", "1.00", "包装", "OPP 胶袋 30×40cm", "单件独立包装"));
        shirt.add(bomItem(10, "M209", "0.020", "0.00", "外箱", "五层瓦楞纸箱 60×40×35", "50 件 / 箱"));
        details.put("B001", bomDetail("B001", shirt, "2026 秋冬男式衬衫基础版，含全部面辅料与包装"));

        // 女式通勤连衣裙：8 道用料
        List<Map<String, Object>> dress = new ArrayList<>();
        dress.add(bomItem(1, "M104", "1.650", "4.00", "大身 / 裙片 / 袖片", "50W/50P 门幅150cm 炭灰", "对格对条，注意经纬向"));
        dress.add(bomItem(2, "M105", "1.200", "3.00", "里布全身", "涤塔夫 190T 黑色", "里布比面布短 2cm"));
        dress.add(bomItem(3, "M106", "0.150", "2.00", "领口 / 腰贴", "无纺粘合衬 20g", "低温粘衬，避免面料起泡"));
        dress.add(bomItem(4, "M203", "1.000", "1.00", "后中", "YKK 5# 18cm 古铜", "隐形拉链，配专用压脚"));
        dress.add(bomItem(5, "M204", "0.018", "5.00", "全线缝", "40S/2 涤纶线 炭灰", "配色线"));
        dress.add(bomItem(6, "M206", "1.000", "0.00", "后领中", "织唛主标 华绫", "—"));
        dress.add(bomItem(7, "M207", "1.000", "0.00", "包装", "吊牌 + 胶针", "—"));
        dress.add(bomItem(8, "M209", "0.025", "0.00", "外箱", "五层瓦楞纸箱", "40 件 / 箱"));
        details.put("B002", bomDetail("B002", dress, "2026 秋冬通勤连衣裙，含里布与隐形拉链"));

        // 休闲直筒西裤：8 道用料
        List<Map<String, Object>> pants = new ArrayList<>();
        pants.add(bomItem(1, "M102", "1.250", "3.00", "裤腿 / 腰头", "T/C 65/35 21S 黑色", "两条裤腿同向裁剪"));
        pants.add(bomItem(2, "M105", "0.350", "2.00", "口袋布", "涤塔夫 190T 黑色", "前袋布"));
        pants.add(bomItem(3, "M106", "0.120", "2.00", "腰头 / 门襟", "无纺粘合衬 20g", "腰头加固"));
        pants.add(bomItem(4, "M203", "1.000", "1.00", "门襟", "YKK 5# 18cm 古铜", "—"));
        pants.add(bomItem(5, "M201", "1.000", "1.00", "腰头", "树脂扣 11.5mm 藏青", "腰头主扣"));
        pants.add(bomItem(6, "M204", "0.022", "5.00", "全线缝", "40S/2 涤纶线 黑色", "含锁眼与钉扣"));
        pants.add(bomItem(7, "M210", "1.000", "0.00", "后腰中", "洗水唛 中英双语", "—"));
        pants.add(bomItem(8, "M208", "1.000", "1.00", "包装", "OPP 胶袋 30×40cm", "单件独立包装"));
        details.put("B003", bomDetail("B003", pants, "V1.2：腰头衬改为 20g 无纺衬，降低起泡率"));

        // 工装夹克：9 道用料
        List<Map<String, Object>> jacket = new ArrayList<>();
        jacket.add(bomItem(1, "M103", "0.780", "4.00", "大身 / 袖片", "精梳棉汗布 180g 本白", "按克重折算，圆筒布开幅"));
        jacket.add(bomItem(2, "M102", "0.320", "3.00", "领子 / 口袋 / 门襟", "T/C 斜纹 黑色", "撞色拼接"));
        jacket.add(bomItem(3, "M106", "0.180", "2.00", "领面 / 门襟", "无纺粘合衬 20g", "—"));
        jacket.add(bomItem(4, "M203", "1.000", "1.00", "前中", "YKK 5# 18cm 古铜", "双向开尾改用 60cm 需另建 BOM"));
        jacket.add(bomItem(5, "M205", "0.420", "3.00", "下摆 / 袖口", "松紧带 2.5cm 黑色", "按尺码分档"));
        jacket.add(bomItem(6, "M204", "0.028", "5.00", "全线缝", "40S/2 涤纶线 本白", "含双针与包缝"));
        jacket.add(bomItem(7, "M206", "1.000", "0.00", "后领中", "织唛主标 华绫", "—"));
        jacket.add(bomItem(8, "M207", "1.000", "0.00", "包装", "吊牌 + 胶针", "—"));
        jacket.add(bomItem(9, "M209", "0.040", "0.00", "外箱", "五层瓦楞纸箱", "25 件 / 箱"));
        details.put("B004", bomDetail("B004", jacket, "2026 秋冬工装夹克，撞色拼接 + 松紧下摆"));
        return Collections.unmodifiableMap(details);
    }

    private static Map<String, Object> bomDetail(String bomId, List<Map<String, Object>> items, String remark) {
        Map<String, Object> head = BOMS.stream()
                .filter(b -> bomId.equals(b.get("id")))
                .findFirst().orElse(row());
        Map<String, Object> p = PRODUCT_INDEX.get(String.valueOf(head.get("product_id")));
        return row(
                "id", head.get("id"), "number", head.get("number"),
                "product_id", head.get("product_id"),
                "product_number", head.get("product_number"), "product_name", head.get("product_name"),
                "product_unit_id", p.get("base_unit_id"), "product_unit_name", p.get("base_unit_name"),
                "version", head.get("version"), "status", "C", "enable", "1", "isskip", "0",
                "yield", bd("98.50"), "bom_remark", remark,
                "create_time", CREATE_TIME, "modify_time", MODIFY_TIME, "audit_time", "2026-09-10 11:05:00",
                "material_entity", items,
                "custom_field", row("sectid", "40", "workshop", "缝制车间", "season", "2026AW")
        );
    }

    /** 单条 BOM 用料分录：自动带出物料名称/编码/单位，并补齐规格、位号、备注 */
    private static Map<String, Object> bomItem(int seq, String materialId, String usage, String scrap,
                                               String machinepos, String model, String remark) {
        Map<String, Object> p = PRODUCT_INDEX.get(materialId);
        String unitId = String.valueOf(p.get("base_unit_id"));
        return row(
                "id", "E" + seq + "-" + materialId,
                "seq", seq,
                "material_id", materialId,
                "material_number", p.get("number"),
                "material_name", p.get("name"),
                "model", model,
                "material_unit_id", unitId,
                "material_baseunit_id", unitId,
                "material_unit_name", p.get("base_unit_name"),
                "dosage_numerator", usage,
                "dosage_denominator", "1",
                "unitqty", bd(usage),
                "scrap", bd(scrap),
                "fixed_loss", bd("0"),
                "machinepos", machinepos,
                "iskeypieces", seq == 1 ? "1" : "0",
                "isrepitem", "0",
                "issue_pattern", "D",
                "material_remark", remark,
                "custom_entity_field", row("loss_reason", "裁剪损耗", "sectid", seq == 1 ? "10" : "40")
        );
    }

    // ==================== 商品详情（辅助属性组合） ====================

    /** 成衣商品详情：颜色 / 尺码组合，供 /jdy/v2/bd/material_detail 返回 */
    public static final Map<String, Map<String, Object>> PRODUCT_DETAILS = buildProductDetails();

    private static Map<String, Map<String, Object>> buildProductDetails() {
        Map<String, Map<String, Object>> details = new LinkedHashMap<>();
        for (Map<String, Object> p : PRODUCTS) {
            if (!"C01".equals(p.get("parent_id"))) {
                continue;
            }
            List<Map<String, Object>> combos = new ArrayList<>();
            combos.add(auxCombo("AV01", "藏青", "AV12", "M", p));
            combos.add(auxCombo("AV01", "藏青", "AV13", "L", p));
            combos.add(auxCombo("AV01", "藏青", "AV14", "XL", p));
            combos.add(auxCombo("AV03", "黑色", "AV13", "L", p));
            combos.add(auxCombo("AV04", "炭灰", "AV11", "S", p));
            details.put(String.valueOf(p.get("id")), row(
                    "id", p.get("id"), "number", p.get("number"), "name", p.get("name"),
                    "is_show_aux_barcode", 1,
                    "aux_entity", combos,
                    "images", Collections.emptyList(),
                    "attachments_url", Collections.emptyList()
            ));
        }
        return Collections.unmodifiableMap(details);
    }

    private static Map<String, Object> auxCombo(String colorId, String colorName,
                                                String sizeId, String sizeName, Map<String, Object> p) {
        return row(
                "aux_id1", colorId, "aux_type_id1", "AT01", "aux1_name", colorName,
                "aux_id2", sizeId, "aux_type_id2", "AT02", "aux2_name", sizeName,
                "barcode", String.valueOf(p.get("barcode")) + "-" + colorId + sizeId,
                "sku_name", p.get("name") + " / " + colorName + " / " + sizeName
        );
    }

    // ==================== 即时库存 ====================

    public static final List<Map<String, Object>> INVENTORY = buildInventory();

    private static List<Map<String, Object>> buildInventory() {
        List<Map<String, Object>> rows = new ArrayList<>();
        addInv(rows, "M101", "WH01", "A-01", "藏青 / 150cm", "1280.500", "1215.000", "FAB-2609-A");
        addInv(rows, "M101", "WH01", "A-02", "藏青 / 150cm", "640.000", "640.000", "FAB-2610-B");
        addInv(rows, "M102", "WH01", "A-03", "黑色 / 150cm", "968.250", "900.000", "FAB-2609-C");
        addInv(rows, "M103", "WH01", "A-04", "本白 / 180g", "312.800", "280.000", "FAB-2610-A");
        addInv(rows, "M104", "WH01", "A-05", "炭灰 / 280g", "756.000", "720.000", "FAB-2608-D");
        addInv(rows, "M105", "WH01", "A-06", "黑色 / 190T", "1520.000", "1500.000", "LIN-2609-A");
        addInv(rows, "M106", "WH01", "A-07", "本白 / 20g", "890.000", "860.000", "LIN-2609-B");
        addInv(rows, "M201", "WH02", "B-01", "藏青 / 11.5mm", "38600", "37500", "ACC-2609-01");
        addInv(rows, "M202", "WH02", "B-02", "藏青 / 9mm", "12400", "12000", "ACC-2609-02");
        addInv(rows, "M203", "WH02", "B-03", "古铜 / 18cm", "8600", "8200", "ACC-2609-03");
        addInv(rows, "M204", "WH02", "B-04", "本色 / 5000m", "268", "250", "THR-2609-01");
        addInv(rows, "M205", "WH02", "B-05", "黑色 / 2.5cm", "2350.000", "2200.000", "ACC-2609-04");
        addInv(rows, "M206", "WH02", "B-06", "华绫 / 主标", "15800", "15000", "LBL-2609-01");
        addInv(rows, "M207", "WH02", "B-07", "吊牌套装", "9600", "9200", "PKG-2609-01");
        addInv(rows, "M208", "WH02", "B-08", "OPP 30×40cm", "22000", "21000", "PKG-2609-02");
        addInv(rows, "M209", "WH02", "B-09", "60×40×35cm", "420", "400", "PKG-2609-03");
        addInv(rows, "M210", "WH02", "B-10", "中英双语", "18600", "18000", "LBL-2609-02");
        addInv(rows, "P001", "WH03", "C-01", "藏青 / L", "860", "820", "FIN-2610-001");
        addInv(rows, "P002", "WH03", "C-02", "炭灰 / M", "420", "400", "FIN-2610-002");
        addInv(rows, "P003", "WH03", "C-03", "黑色 / 32", "635", "600", "FIN-2610-003");
        addInv(rows, "P004", "WH03", "C-04", "本白 / XL", "318", "300", "FIN-2610-004");
        return Collections.unmodifiableList(rows);
    }

    private static void addInv(List<Map<String, Object>> rows, String materialId, String stockId,
                               String spId, String auxName, String qty, String validQty, String batchNo) {
        Map<String, Object> p = PRODUCT_INDEX.get(materialId);
        rows.add(row(
                "material_id", materialId,
                "material_number", p.get("number"), "material_name", p.get("name"),
                "material_model", p.get("model"),
                "stock_id", stockId, "stock_number", stockNumber(stockId),
                "stockid_name", stockName(stockId),
                "sp_id", spId, "sp_name", spId,
                "aux_prop_id", "AV01:" + spId, "aux_prop_name", auxName,
                "base_unit_id", p.get("base_unit_id"), "base_unit_name", p.get("base_unit_name"),
                "batch_no", batchNo,
                "qty", bd(qty), "valid_qty", bd(validQty),
                "aux_qty", bd(qty), "valid_aux_qty", bd(validQty)
        ));
    }

    // ==================== 生产工单 ====================

    /**
     * 制衣厂生产任务单：裁剪(10) / 缝制(40) / 整烫包装(80) 三个工段，
     * 与 MES 大屏看板的 sectid 口径保持一致。
     */
    public static final List<Map<String, Object>> MO_TASKS = buildMoTasks();

    private static List<Map<String, Object>> buildMoTasks() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(moTask("MO01", "MO-2026-1001", "P001", "3000", "3000", "10", "裁剪车间",
                "2026-11-02", "2026-11-06", "C", "SO-2026-0812"));
        rows.add(moTask("MO02", "MO-2026-1002", "P001", "3000", "2180", "40", "缝制车间",
                "2026-11-06", "2026-11-17", "Z", "SO-2026-0812"));
        rows.add(moTask("MO03", "MO-2026-1003", "P001", "3000", "860", "80", "整烫包装车间",
                "2026-11-17", "2026-11-20", "Z", "SO-2026-0812"));
        rows.add(moTask("MO04", "MO-2026-1004", "P002", "1200", "1200", "10", "裁剪车间",
                "2026-11-04", "2026-11-07", "C", "SO-2026-0835"));
        rows.add(moTask("MO05", "MO-2026-1005", "P002", "1200", "740", "40", "缝制车间",
                "2026-11-07", "2026-11-18", "Z", "SO-2026-0835"));
        rows.add(moTask("MO06", "MO-2026-1006", "P003", "2400", "1560", "40", "缝制车间",
                "2026-11-05", "2026-11-16", "Z", "SO-2026-0841"));
        rows.add(moTask("MO07", "MO-2026-1007", "P004", "900", "420", "40", "缝制车间",
                "2026-11-08", "2026-11-19", "Z", "SO-2026-0860"));
        rows.add(moTask("MO08", "MO-2026-1008", "P004", "900", "180", "80", "整烫包装车间",
                "2026-11-19", "2026-11-22", "Z", "SO-2026-0860"));
        return Collections.unmodifiableList(rows);
    }

    private static Map<String, Object> moTask(String id, String number, String productId,
                                              String qty, String finishedQty, String sectId,
                                              String workshop, String planStart, String planFinish,
                                              String status, String orderNo) {
        Map<String, Object> p = PRODUCT_INDEX.get(productId);
        return row(
                "id", id, "number", number,
                "product_id", productId,
                "product_number", p.get("number"), "product_name", p.get("name"),
                "qty", bd(qty), "finished_qty", bd(finishedQty),
                "unit_id", p.get("base_unit_id"), "unit_name", p.get("base_unit_name"),
                "sectid", sectId, "sect_name", sectName(sectId), "workshop", workshop,
                "plan_start_time", planStart, "plan_finish_time", planFinish,
                "status", status, "order_no", orderNo,
                "create_time", "2026-10-28 08:30:00", "modify_time", MODIFY_TIME
        );
    }

    // ==================== 工具方法 ====================

    public static Map<String, Object> unitDetail(String id, String number) {
        for (Map<String, Object> u : UNITS) {
            boolean byId = id != null && !id.trim().isEmpty() && id.trim().equals(u.get("id"));
            boolean byNumber = number != null && !number.trim().isEmpty()
                    && number.trim().equalsIgnoreCase(String.valueOf(u.get("number")));
            if (byId || byNumber) {
                return row(
                        "id", u.get("id"), "number", u.get("number"), "name", u.get("name"),
                        "long_number", u.get("number"), "conversion_type", 1,
                        "enable", "1", "is_leaf", true, "level", 1,
                        "precision", u.get("precision"), "precision_account", 1,
                        "creator_id", "1001", "create_time", CREATE_TIME,
                        "modifier_id", "1001", "modify_time", MODIFY_TIME
                );
            }
        }
        return null;
    }

    public static Map<String, Object> accountInfo() {
        return row(
                "companyName", COMPANY_NAME,
                "accountName", ACCOUNT_NAME,
                "accountId", ACCOUNT_ID,
                "outerInstanceId", OUTER_INSTANCE_ID,
                "domain", DOMAIN,
                "industry", "纺织服装 / 成衣制造",
                "workshops", Arrays.asList("裁剪车间(10)", "缝制车间(40)", "整烫包装(80)"),
                "warehouses", Arrays.asList("面料仓", "辅料仓", "成品仓", "裁片中转仓"),
                "season", "2026 秋冬 (AW26)"
        );
    }

    /** 可直接填入「租户金蝶配置」表单的演示参数 */
    public static Map<String, Object> demoConfig() {
        return row(
                "clientId", CLIENT_ID,
                "appKey", APP_KEY,
                "appSecret", APP_SECRET,
                "signSecret", SIGN_SECRET,
                "gatewayUrl", GATEWAY_URL,
                "domain", DOMAIN,
                "outerInstanceId", OUTER_INSTANCE_ID,
                "accountId", ACCOUNT_ID,
                "autoSyncAuth", 0,
                "status", 1,
                "remark", "制衣厂演示账套（模拟金蝶，数据仅供演示，不连真实开放平台）"
        );
    }

    public static Map<String, Object> summary() {
        return row(
                "company", COMPANY_NAME,
                "account", ACCOUNT_NAME,
                "measureUnits", UNITS.size(),
                "categories", CATEGORIES.size(),
                "materials", PRODUCTS.size(),
                "finishedGoods", 4,
                "boms", BOMS.size(),
                "bomItems", BOM_DETAILS.values().stream().mapToInt(d -> {
                    Object items = d.get("material_entity");
                    return items instanceof List ? ((List<?>) items).size() : 0;
                }).sum(),
                "warehouses", STOCKS.size(),
                "inventoryRows", INVENTORY.size(),
                "moTasks", MO_TASKS.size(),
                "auxTypes", AUX_TYPES.size(),
                "auxValues", AUX_VALUES.size()
        );
    }

    private static String categoryName(String id) {
        for (Map<String, Object> c : CATEGORIES) {
            if (id.equals(c.get("id"))) {
                return String.valueOf(c.get("name"));
            }
        }
        return "";
    }

    private static String stockName(String id) {
        for (Map<String, Object> s : STOCKS) {
            if (id.equals(s.get("id"))) {
                return String.valueOf(s.get("name"));
            }
        }
        return "";
    }

    private static String stockNumber(String id) {
        for (Map<String, Object> s : STOCKS) {
            if (id.equals(s.get("id"))) {
                return String.valueOf(s.get("number"));
            }
        }
        return "";
    }

    private static String sectName(String sectId) {
        if ("10".equals(sectId)) {
            return "裁剪";
        }
        if ("40".equals(sectId)) {
            return "缝制";
        }
        if ("80".equals(sectId)) {
            return "整烫包装";
        }
        return "其他";
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    /** 有序 Map 构造：row("k1", v1, "k2", v2, ...) */
    static Map<String, Object> row(Object... kv) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }
}
