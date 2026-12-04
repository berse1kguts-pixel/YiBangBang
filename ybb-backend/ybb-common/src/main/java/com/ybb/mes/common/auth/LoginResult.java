package com.ybb.mes.common.auth;

import com.ybb.mes.common.system.entity.SysMenu;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 登录 / 当前用户信息返回
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private String token;

    private String userType;

    private Long userId;

    private String username;

    private String realName;

    private String tenantId;

    private String tenantName;

    /** 头像（base64 data URL，企业端使用） */
    private String avatar;

    /** 是否租户超级管理员 */
    private boolean admin;

    /** 可访问菜单树（企业端使用） */
    private List<SysMenu> menus;

    /**
     * 角色编码列表（企业端使用）
     * 用于字段级可见性控制，例如计件工价仅技术科 / IE / 管理层可见
     */
    private List<String> roleCodes;

    /**
     * 移动端工位视角（用户级固定属性）：WORKER 加工工人 / QC 质检工人 / LEADER 组长 / MANAGER 车间主任 / BOSS 老板
     * 工位端据此决定登录后看到的界面
     */
    private String mobileView;
}
