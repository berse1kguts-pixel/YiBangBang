package com.ybb.mes.common.enums;

/**
 * 裁床扎包状态码。
 */
public enum BundleStatus {

    /** 待发料 */
    WAIT_ISSUE("WAIT_ISSUE"),
    /** 已发料 */
    ISSUED("ISSUED"),
    /** 在制 */
    IN_PROGRESS("IN_PROGRESS"),
    /** 已完工 */
    FINISHED("FINISHED"),
    /** 外协中（已发外协加工厂，回厂质检合格后恢复发出前状态） */
    OUTSOURCE("OUTSOURCE"),
    /** 正常 */
    NORMAL("NORMAL"),
    /** 作废 */
    VOID("VOID");

    private final String code;

    BundleStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static BundleStatus of(String code) {
        for (BundleStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 判断给定码值是否等于当前状态 */
    public boolean is(String code) {
        return this.code.equals(code);
    }
}
