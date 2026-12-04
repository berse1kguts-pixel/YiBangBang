package com.ybb.mes.tenant.production.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.production.model.vo.BossBoardVO;
import com.ybb.mes.tenant.production.model.vo.LeaderBoardVO;
import com.ybb.mes.tenant.production.model.vo.ManagerBoardVO;
import com.ybb.mes.tenant.production.service.BoardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 企业端 - 移动端工位看板（车间主任 / 老板 / 组长）
 */
@Tag(name = "企业端 - 移动端工位看板", description = "车间主任生产大盘、老板经营概览、组长工段任务完成情况")
@RestController
@RequestMapping("/api/tenant/board")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @Operation(summary = "车间主任生产大盘（订单完成度/压力/未排产/交付风险/工段在制）")
    @GetMapping("/manager")
    public R<ManagerBoardVO> manager() {
        return R.ok(boardService.managerBoard());
    }

    @Operation(summary = "老板经营概览（准时交付率/在手订单/产出/合格率/延误风险）")
    @GetMapping("/boss")
    public R<BossBoardVO> boss() {
        return R.ok(boardService.bossBoard());
    }

    @Operation(summary = "组长工段任务完成情况（按所属工段/班组过滤）")
    @GetMapping("/leader")
    public R<LeaderBoardVO> leader() {
        return R.ok(boardService.leaderBoard());
    }
}
