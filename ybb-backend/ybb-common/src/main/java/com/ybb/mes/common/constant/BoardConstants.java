package com.ybb.mes.common.constant;

/**
 * 生产看板阈值与比例换算常量。
 */
public final class BoardConstants {

    /** 主任看板：未来 N 天内需交付视为订单压力 */
    public static final int DELIVERY_RISK_DAYS = 7;

    /** 老板看板：未来 N 天内到期视为延误风险 */
    public static final int BOSS_RISK_DAYS = 3;

    /** 交付风险：未来 N 天内到期标记为紧急 */
    public static final int RISK_URGENT_DAYS = 2;

    /** 百分比换算基数 */
    public static final int PCT_SCALE = 100;

    private BoardConstants() {
    }
}
