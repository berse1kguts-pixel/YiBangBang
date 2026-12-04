package com.ybb.mes.common.enums;

/**
 * 扎包工序状态码。
 */
public enum ProcessStepStatus {

    /** 待报工（尚未开始） */
    PENDING("PENDING"),
    /** 可报工 */
    READY("READY"),
    /** 已完工 */
    DONE("DONE"),
    /** 锁定（前置工序未完成） */
    LOCKED("LOCKED");

    private final String code;

    ProcessStepStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static ProcessStepStatus of(String code) {
        for (ProcessStepStatus value : values()) {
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
