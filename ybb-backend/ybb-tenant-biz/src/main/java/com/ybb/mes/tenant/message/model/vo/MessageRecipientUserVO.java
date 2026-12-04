package com.ybb.mes.tenant.message.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 消息接收人视图对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecipientUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户主键ID */
    private Long userId;

    /** 登录账号/工号 */
    private String username;

    /** 真实姓名 */
    private String realName;

    /** 移动端工位视角 (如 WORKER, QC, LEADER, MANAGER, BOSS) */
    private String mobileView;
}
