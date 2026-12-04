package com.ybb.mes.common.enums;

/**
 * 质检结论。
 */
public enum QcInspectResult {

    /** 待检 */
    PENDING("PENDING"),
    /** 合格 */
    PASS("PASS"),
    /** 不合格 */
    FAIL("FAIL"),
    /** 返修 */
    REWORK("REWORK"),
    /** 报废 */
    SCRAP("SCRAP");

    private final String code;

    QcInspectResult(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static QcInspectResult of(String code) {
        for (QcInspectResult value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 判断给定码值是否等于当前结论 */
    public boolean is(String code) {
        return this.code.equals(code);
    }
}
