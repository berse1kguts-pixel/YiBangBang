package com.ybb.mes.tenant.production.service;

import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.production.model.dto.ScheduleSaveReq;
import com.ybb.mes.tenant.production.model.vo.ScheduleRemarkVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleSectionProgressVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleVO;

import java.util.List;

/**
 * 生产排产服务
 */
public interface ScheduleService {

    PageResult<ScheduleVO> page(long page, long size, String keyword, String status);

    ScheduleVO detail(Long id);

    /** 工段/工序完工进度（按商品分组） */
    ScheduleSectionProgressVO sectionProgress(Long id);

    ScheduleVO create(ScheduleSaveReq req);

    void update(Long id, ScheduleSaveReq req);

    void audit(Long id);

    /** 弃审：已审核排产单退回草稿 */
    void unaudit(Long id);

    /** 开工：已审核排产单进入生产中 */
    void start(Long id);

    /** 暂停：生产中排产单临时停止 */
    void pause(Long id);

    /** 恢复开工：已暂停排产单回到生产中 */
    void resume(Long id);

    /** 完工：生产中排产单完工 */
    void finish(Long id);

    /** 排产单备注列表（按时间倒序） */
    List<ScheduleRemarkVO> listRemarks(Long id);

    /** 追加排产单备注 */
    void addRemark(Long id, String content);

    /** 关闭：草稿/已审核/生产中排产单作废，并释放占用的排产数量 */
    void close(Long id, String reason);

    void delete(Long id);
}
