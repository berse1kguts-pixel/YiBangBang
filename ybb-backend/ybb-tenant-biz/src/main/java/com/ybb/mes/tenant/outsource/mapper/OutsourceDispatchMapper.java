package com.ybb.mes.tenant.outsource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ybb.mes.tenant.outsource.model.entity.OutsourceDispatch;
import com.ybb.mes.tenant.outsource.model.vo.OutsourceScheduleProgressVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 委外加工扎包登记 Mapper
 */
@Mapper
public interface OutsourceDispatchMapper extends BaseMapper<OutsourceDispatch> {

    /**
     * 按排产单号汇总委外发出/回收件数：
     * os_bundle_dispatch.bundle_id → cut_bundle.cut_plan_id → cut_plan.schedule_no
     */
    @Select("""
            <script>
            SELECT p.schedule_no AS schedule_no,
                   SUM(COALESCE(d.qty, 0)) AS dispatch_qty,
                   SUM(COALESCE(d.returned_qty, 0)) AS returned_qty
            FROM os_bundle_dispatch d
            JOIN cut_bundle cb ON cb.id = d.bundle_id AND cb.tenant_id = d.tenant_id
            JOIN cut_plan p ON p.id = cb.cut_plan_id AND p.tenant_id = cb.tenant_id
            WHERE d.tenant_id = #{tenantId}
              AND (d.status IS NULL OR d.status != 'CANCELLED')
              AND p.schedule_no IN
              <foreach collection="scheduleNos" item="s" open="(" separator="," close=")">#{s}</foreach>
            GROUP BY p.schedule_no
            </script>
            """)
    List<OutsourceScheduleProgressVO> selectScheduleProgressByScheduleNos(@Param("tenantId") String tenantId,
                                                                           @Param("scheduleNos") List<String> scheduleNos);
}
