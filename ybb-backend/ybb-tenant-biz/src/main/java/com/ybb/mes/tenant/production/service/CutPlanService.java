package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.CutPlanPreviewReq;
import com.ybb.mes.tenant.production.model.dto.CutPlanSaveReq;
import com.ybb.mes.tenant.production.model.vo.CutPlanItemVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanScheduleOptionVO;
import com.ybb.mes.tenant.production.model.vo.CutPlanVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 裁剪计划与配料服务（计划层）
 */
public interface CutPlanService {

    PageResult<CutPlanVO> page(long page, long size, String keyword, String status, LocalDate cutDate);

    /** 分页（含班组过滤，工作台用） */
    PageResult<CutPlanVO> page(long page, long size, String keyword, String status, LocalDate cutDate, String teamName);

    /** 分页（含班组过滤 + 仅未完成裁剪单，工作台"裁剪任务"用） */
    PageResult<CutPlanVO> pageUnfinished(long page, long size, String status, String teamName);

    /**
     * 可创建裁剪计划的排产单（含已排满的颜色/尺码，裁剪数量由用户自行填写）
     *
     * @param excludePlanId 编辑计划时排除本计划已占用的数量
     */
    List<CutPlanScheduleOptionVO> scheduleOptions(Long excludePlanId);

    CutPlanVO detail(Long id);

    CutPlanVO create(CutPlanSaveReq req);

    void update(Long id, CutPlanSaveReq req);

    /** 下达：草稿转已下达 */
    void confirm(Long id);

    /** 关闭：未下达或已下达的裁剪计划作废 */
    void close(Long id, String reason);

    void delete(Long id);

    /** 配料分析：按床次中的颜色/尺码分别取锁定的 BOM 展开用料并汇总 */
    List<CutPlanItemVO> previewBom(CutPlanPreviewReq req);
}
