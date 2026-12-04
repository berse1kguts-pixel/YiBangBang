package com.ybb.mes.common.open;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 数据开放中心与 MCP 授权 Scope 常量
 */
public final class OpenScope {

    public static final String BOARD_READ = "mes:board:read";
    public static final String ORDER_READ = "mes:order:read";
    public static final String PRODUCT_READ = "mes:product:read";
    public static final String INVENTORY_READ = "mes:inventory:read";
    public static final String QC_READ = "mes:qc:read";
    public static final String HANGER_WRITE = "mes:hanger:write";

    public static final Map<String, String> DESCRIPTIONS = new LinkedHashMap<>();

    static {
        DESCRIPTIONS.put(BOARD_READ, "全厂经营看板与车间在制大盘查询");
        DESCRIPTIONS.put(ORDER_READ, "生产任务单、交期进度与排产状态查询");
        DESCRIPTIONS.put(PRODUCT_READ, "商品档案与 BOM 配方结构查询");
        DESCRIPTIONS.put(INVENTORY_READ, "金蝶物料实时库存查询");
        DESCRIPTIONS.put(QC_READ, "质检记录与全厂合格率统计查询");
        DESCRIPTIONS.put(HANGER_WRITE, "吊挂数采边缘端产量流水上报");
    }

    private OpenScope() {
    }
}
