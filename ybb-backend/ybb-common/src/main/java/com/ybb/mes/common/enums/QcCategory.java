package com.ybb.mes.common.enums;

/**
 * 质检类别（与生产工段区分，含整烫与安全类）。
 */
public enum QcCategory {

    /** 裁剪 */
    CUT("CUT"),
    /** 缝制 */
    SEW("SEW"),
    /** 后道 */
    PACK("PACK"),
    /** 整烫 */
    IRON("IRON"),
    /** 安全 */
    SAFE("SAFE");

    private final String code;

    QcCategory(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static QcCategory of(String code) {
        for (QcCategory value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 判断给定码值是否等于当前类别 */
    public boolean is(String code) {
        return this.code.equals(code);
    }
}
