package com.ybb.mes.tenant.production.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ybb.mes.tenant.production.model.entity.CutBundle;
import com.ybb.mes.tenant.production.model.vo.CutBundleOverviewVO;
import com.ybb.mes.tenant.production.model.vo.CutBundlePendingBedVO;
import com.ybb.mes.tenant.production.model.vo.ScheduleFinishedQtyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 裁片扎包 Mapper
 */
@Mapper
public interface CutBundleMapper extends BaseMapper<CutBundle> {

    /**
     * 待分包床次：裁剪计划已下达，且本床已报工件数大于已分包件数
     */
    @Select("""
            SELECT b.id AS bed_id,
                   b.cut_plan_id AS cut_plan_id,
                   p.cut_plan_no AS cut_plan_no,
                   p.schedule_no AS schedule_no,
                   p.product_number AS product_number,
                   p.product_name AS product_name,
                   p.team_name AS team_name,
                   p.cut_date AS cut_date,
                   b.bed_no AS bed_no,
                   b.layer_count AS layer_count,
                   b.plan_qty AS plan_qty,
                   COALESCE(s.reported_qty, 0) AS reported_qty,
                   COALESCE(bb.bundled_qty, 0) AS bundled_qty,
                   COALESCE(s.reported_qty, 0) - COALESCE(bb.bundled_qty, 0) AS remaining_qty,
                   COALESCE(bb.bundle_count, 0) AS bundle_count
            FROM cut_plan_bed b
            JOIN cut_plan p ON p.id = b.cut_plan_id AND p.tenant_id = b.tenant_id
            LEFT JOIN (
                SELECT bed_id, SUM(actual_qty) AS reported_qty
                FROM cut_plan_size
                WHERE tenant_id = #{tenantId}
                GROUP BY bed_id
            ) s ON s.bed_id = b.id
            LEFT JOIN (
                SELECT bed_id, SUM(qty) AS bundled_qty, COUNT(*) AS bundle_count
                FROM cut_bundle
                WHERE tenant_id = #{tenantId} AND status <> 'VOID'
                GROUP BY bed_id
            ) bb ON bb.bed_id = b.id
            WHERE b.tenant_id = #{tenantId}
              AND p.status = 'CONFIRMED'
              AND (#{includeFinished} = 1 OR COALESCE(s.reported_qty, 0) > COALESCE(bb.bundled_qty, 0))
              AND (#{keyword} IS NULL OR #{keyword} = ''
                   OR p.cut_plan_no LIKE CONCAT('%', #{keyword}, '%')
                   OR p.schedule_no LIKE CONCAT('%', #{keyword}, '%')
                   OR p.product_number LIKE CONCAT('%', #{keyword}, '%')
                   OR p.product_name LIKE CONCAT('%', #{keyword}, '%')
                   OR b.bed_no LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY p.cut_date DESC, p.id DESC, b.id ASC
            """)
    IPage<CutBundlePendingBedVO> selectPendingBeds(IPage<CutBundlePendingBedVO> page,
                                                   @Param("tenantId") String tenantId,
                                                   @Param("keyword") String keyword,
                                                   @Param("includeFinished") Integer includeFinished);

    /**
     * 分包概览指标
     */
    @Select("""
            SELECT COALESCE(SUM(t.remaining_qty), 0) AS pending_qty,
                   COUNT(t.bed_id) AS pending_bed_count,
                   (SELECT COUNT(*) FROM cut_bundle cb
                    WHERE cb.tenant_id = #{tenantId}
                      AND cb.status <> 'VOID'
                      AND cb.created_time >= CURDATE()
                      AND cb.created_time < DATE_ADD(CURDATE(), INTERVAL 1 DAY)) AS today_bundle_count,
                   (SELECT COALESCE(SUM(cb.qty), 0) FROM cut_bundle cb
                    WHERE cb.tenant_id = #{tenantId}
                      AND cb.status <> 'VOID'
                      AND cb.created_time >= CURDATE()
                       AND cb.created_time < DATE_ADD(CURDATE(), INTERVAL 1 DAY)) AS today_qty
            FROM (
                SELECT b.id AS bed_id,
                       COALESCE(s.reported_qty, 0) - COALESCE(bb.bundled_qty, 0) AS remaining_qty
                FROM cut_plan_bed b
                JOIN cut_plan p ON p.id = b.cut_plan_id AND p.tenant_id = b.tenant_id
                LEFT JOIN (
                    SELECT bed_id, SUM(actual_qty) AS reported_qty
                    FROM cut_plan_size
                    WHERE tenant_id = #{tenantId}
                    GROUP BY bed_id
                ) s ON s.bed_id = b.id
                LEFT JOIN (
                    SELECT bed_id, SUM(qty) AS bundled_qty
                    FROM cut_bundle
                    WHERE tenant_id = #{tenantId} AND status <> 'VOID'
                    GROUP BY bed_id
                ) bb ON bb.bed_id = b.id
                WHERE b.tenant_id = #{tenantId}
                  AND p.status = 'CONFIRMED'
                  AND COALESCE(s.reported_qty, 0) > COALESCE(bb.bundled_qty, 0)
            ) t
            """)
    CutBundleOverviewVO selectOverview(@Param("tenantId") String tenantId);

    /** 按排产单号统计成品件数（末道工序完成=FInISHED 扎包的 qty 之和） */
    @Select("""
            <script>
            SELECT p.schedule_no AS schedule_no, COALESCE(SUM(cb.qty), 0) AS finished_qty
            FROM cut_bundle cb
            JOIN cut_plan p ON p.id = cb.cut_plan_id AND p.tenant_id = cb.tenant_id
            WHERE cb.tenant_id = #{tenantId}
              AND cb.status = 'FINISHED'
              AND p.schedule_no IN
              <foreach collection="scheduleNos" item="s" open="(" separator="," close=")">#{s}</foreach>
            GROUP BY p.schedule_no
            </script>
            """)
    List<ScheduleFinishedQtyVO> selectFinishedQtyByScheduleNos(@Param("tenantId") String tenantId,
                                                                @Param("scheduleNos") List<String> scheduleNos);

    /** 按排产明细行统计成品件数：cut_bundle.cut_plan_size_id → cut_plan_size.schedule_item_id */
    @Select("""
            <script>
            SELECT cps.schedule_item_id AS schedule_item_id, COALESCE(SUM(cb.qty), 0) AS finished_qty
            FROM cut_bundle cb
            JOIN cut_plan_size cps ON cps.id = cb.cut_plan_size_id AND cps.tenant_id = cb.tenant_id
            WHERE cb.tenant_id = #{tenantId}
              AND cb.status = 'FINISHED'
              AND cps.schedule_item_id IN
              <foreach collection="scheduleItemIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY cps.schedule_item_id
            </script>
            """)
    List<ScheduleFinishedQtyVO> selectFinishedQtyByScheduleItemIds(@Param("tenantId") String tenantId,
                                                                    @Param("scheduleItemIds") List<Long> scheduleItemIds);
}
