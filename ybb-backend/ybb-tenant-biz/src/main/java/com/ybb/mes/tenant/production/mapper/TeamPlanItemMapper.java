package com.ybb.mes.tenant.production.mapper;

import com.ybb.mes.tenant.production.model.vo.TeamPlanScheduleItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 班组计划可选明细行：跨生产单搜索已审核/生产中的排产明细
 */
@Mapper
public interface TeamPlanItemMapper {

    @Select("""
            <script>
            SELECT i.id AS schedule_item_id, i.schedule_id AS schedule_id, s.schedule_no AS schedule_no,
                   i.product_number AS product_number, i.product_name AS product_name,
                   i.color_name AS color_name, i.size_code AS size_code, i.schedule_qty AS schedule_qty,
                   s.delivery_date AS delivery_date
            FROM ps_schedule_item i
            JOIN ps_schedule s ON s.id = i.schedule_id AND s.tenant_id = i.tenant_id
            WHERE i.tenant_id = #{tenantId}
              AND s.status IN ('AUDITED','IN_PROD')
            <if test="keyword != null and keyword != ''">
              AND (s.schedule_no LIKE CONCAT('%', #{keyword}, '%')
                   OR i.product_number LIKE CONCAT('%', #{keyword}, '%')
                   OR i.product_name LIKE CONCAT('%', #{keyword}, '%')
                   OR i.color_name LIKE CONCAT('%', #{keyword}, '%')
                   OR i.size_code LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY s.id DESC, i.id ASC
            LIMIT #{limit}
            </script>
            """)
    List<TeamPlanScheduleItemVO> selectAssignableItems(@Param("tenantId") String tenantId,
                                                       @Param("keyword") String keyword,
                                                       @Param("limit") int limit);
}
