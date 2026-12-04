package com.ybb.mes.common.constant;

/**
 * 系统通用角色编码常量
 */
public final class RoleConstants {

    /** 角色编码统一前缀 */
    public static final String PREFIX = "ROLE_";

    /** 企业管理员 */
    public static final String ADMIN = "ROLE_ADMIN";

    /** 配料仓管员 */
    public static final String WAREHOUSE = "ROLE_WAREHOUSE";

    /** 生产计划排产员 */
    public static final String PLANNER = "ROLE_PLANNER";

    /** 跟单员 / 生产跟单 */
    public static final String MERCHANDISER = "ROLE_MERCHANDISER";

    /** 质量主管/质检员 */
    public static final String QC = "ROLE_QC";

    /** 车间管理/车间主任 */
    public static final String MANAGER = "ROLE_MANAGER";

    /** 企业高管/老板 */
    public static final String BOSS = "ROLE_BOSS";

    /** 班组长 */
    public static final String LEADER = "ROLE_LEADER";

    /** 车间一线操作工人 */
    public static final String WORKER = "ROLE_WORKER";

    private RoleConstants() {
    }
}
