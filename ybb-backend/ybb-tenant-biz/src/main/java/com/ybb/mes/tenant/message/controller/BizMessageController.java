package com.ybb.mes.tenant.message.controller;

import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.tenant.message.model.dto.MessageQueryReq;
import com.ybb.mes.tenant.message.model.vo.MessageRecipientUserVO;
import com.ybb.mes.tenant.message.model.vo.UserMessageVO;
import com.ybb.mes.tenant.message.service.BizMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "企业端 - 业务流转消息中心")
@RestController
@RequestMapping("/api/tenant/messages")
@RequiredArgsConstructor
public class BizMessageController {

    private final BizMessageService bizMessageService;

    @Operation(summary = "个人消息列表 (支持分页与未读筛选)")
    @GetMapping
    public R<PageResult<UserMessageVO>> list(MessageQueryReq req) {
        return R.ok(bizMessageService.listMyMessages(req));
    }

    @Operation(summary = "未读消息计数 (用于顶栏和移动端徽标)")
    @GetMapping("/unread-count")
    public R<Long> countUnread() {
        return R.ok(bizMessageService.countMyUnread());
    }

    @Operation(summary = "标记消息为已读")
    @PostMapping("/read")
    public R<Void> markAsRead(@RequestBody List<Long> ids) {
        bizMessageService.markAsRead(ids);
        return R.ok();
    }

    @Operation(summary = "全部标记为已读")
    @PostMapping("/read-all")
    public R<Void> markAllAsRead() {
        bizMessageService.markAllAsRead();
        return R.ok();
    }

    @Operation(summary = "按角色编码查询当前租户将接收通知的人员列表")
    @GetMapping("/users-by-role")
    public R<List<MessageRecipientUserVO>> listUsersByRole(@RequestParam String roleCode) {
        String tenantId = AuthContext.tenantId();
        List<SysUser> users = bizMessageService.getUsersByRole(tenantId, roleCode);
        List<MessageRecipientUserVO> result = users.stream()
                .map(u -> MessageRecipientUserVO.builder()
                        .userId(u.getId())
                        .username(u.getUsername())
                        .realName(u.getRealName())
                        .mobileView(u.getMobileView())
                        .build())
                .toList();
        return R.ok(result);
    }
}
