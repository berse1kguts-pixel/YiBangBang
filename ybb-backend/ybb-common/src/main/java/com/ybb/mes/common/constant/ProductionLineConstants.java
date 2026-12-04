package com.ybb.mes.common.constant;

import java.util.Set;

/**
 * 产线（吊挂系统）固定码值。
 */
public final class ProductionLineConstants {

    /** 吊挂品牌：衣拿 */
    public static final String BRAND_INB = "INB";
    /** 吊挂品牌：圣瑞思 */
    public static final String BRAND_SRJ = "SRJ";
    /** 吊挂品牌：特高特 */
    public static final String BRAND_TGT = "TGT";
    /** 吊挂品牌：杰克 */
    public static final String BRAND_JACK = "JACK";
    /** 吊挂品牌：其他 */
    public static final String BRAND_OTHER = "OTHER";

    public static final Set<String> BRANDS = Set.of(
            BRAND_INB, BRAND_SRJ, BRAND_TGT, BRAND_JACK, BRAND_OTHER);

    /** 通信协议：TCP 私有协议 */
    public static final String PROTOCOL_TCP = "TCP";
    /** 通信协议：HTTP 接口 */
    public static final String PROTOCOL_HTTP = "HTTP";
    /** 通信协议：串口 */
    public static final String PROTOCOL_SERIAL = "SERIAL";

    public static final Set<String> PROTOCOLS = Set.of(
            PROTOCOL_TCP, PROTOCOL_HTTP, PROTOCOL_SERIAL);

    /** 状态：启用 */
    public static final String STATUS_ENABLED = "ENABLED";
    /** 状态：停用 */
    public static final String STATUS_DISABLED = "DISABLED";

    private ProductionLineConstants() {
    }
}
