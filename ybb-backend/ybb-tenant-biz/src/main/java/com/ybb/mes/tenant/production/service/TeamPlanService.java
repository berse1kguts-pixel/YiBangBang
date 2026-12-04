package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.TeamPlanBatchSaveReq;
import com.ybb.mes.tenant.production.model.vo.TeamPlanAssignVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanBatchVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanCalendarVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanScheduleItemVO;
import com.ybb.mes.tenant.production.model.vo.TeamPlanTeamViewVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 班组计划与分配服务
 *
 * <p>同一排产明细行（颜色/尺码）对每个班组都是独立的一整批：裁剪组 1000、缝制组 1000，
 * 不互相占用。一次分配保存为一个批次，批次内记录各明细行每天分配件数。无工序字段。
 */
public interface TeamPlanService {

    /** 班组日历：行=班组，列=日期 */
    TeamPlanCalendarVO calendar(LocalDate startDate, LocalDate endDate);

    /** 某天某班组的分配明细（日历单元格点击） */
    PageResult<TeamPlanAssignVO> dayAssignments(long page, long size, Long teamId, LocalDate workDate);

    /** 班组维度计划列表：一个班组的一个明细行，带逐日分配数量（分页） */
    PageResult<TeamPlanTeamViewVO> teamView(long page, long size, Long teamId,
                                            LocalDate startDate, LocalDate endDate,
                                            String scheduleNo, String product);

    /** 跨生产单搜索可分配的排产明细行 */
    List<TeamPlanScheduleItemVO> assignableItems(String keyword, Long teamId);

    /** 分配批次分页 */
    PageResult<TeamPlanBatchVO> batches(long page, long size, String keyword, Long teamId,
                                        LocalDate startDate, LocalDate endDate);

    /** 批次详情（含每日分配明细） */
    TeamPlanBatchVO batchDetail(Long id);

    /** 新建分配批次（多明细行 × 多天） */
    void createBatch(TeamPlanBatchSaveReq req);

    /** 删除整个批次 */
    void deleteBatch(Long id);

    /** 删除单条分配明细 */
    void deleteAssignment(Long id);

    /** 删除某班组某生产单的全部分配 */
    void removeTeamPlan(Long teamId, Long scheduleId);
}
