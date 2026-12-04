package com.ybb.mes.tenant.production.service;

import com.ybb.mes.tenant.production.model.vo.BossBoardVO;
import com.ybb.mes.tenant.production.model.vo.LeaderBoardVO;
import com.ybb.mes.tenant.production.model.vo.ManagerBoardVO;

/**
 * 移动端看板（按工位视角取数）：
 * 车间主任生产大盘 / 老板经营概览 / 组长工段任务
 */
public interface BoardService {

    /** 车间主任：订单完成度、订单压力、未排产、交付风险、各工段在制 */
    ManagerBoardVO managerBoard();

    /** 老板：准时交付率、在手订单、今日产出、质量合格率、延误风险 */
    BossBoardVO bossBoard();

    /** 组长：本工段下发任务完成情况（按所属工段/班组过滤） */
    LeaderBoardVO leaderBoard();
}
