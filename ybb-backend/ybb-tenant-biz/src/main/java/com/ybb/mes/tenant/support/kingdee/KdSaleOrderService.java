package com.ybb.mes.tenant.support.kingdee;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.config.KingdeeConfig;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.basicdata.mapper.MoTaskMapper;
import com.ybb.mes.tenant.basicdata.model.entity.MoTask;
import com.ybb.mes.tenant.production.model.vo.SaleOrderItemVO;
import com.ybb.mes.tenant.production.model.vo.SaleOrderVO;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 金蝶销售订单明细查询：由生产任务单关联的销售订单号定位并读取订单头 + 商品分录。
 *
 * <p>金蝶各账套自定义字段命名存在差异，此处对常见字段名做兼容解析。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KdSaleOrderService {

    private final KingdeeConnector kingdeeConnector;
    private final KdCredentialProvider credentialProvider;
    private final MoTaskMapper taskMapper;

    public SaleOrderVO getByTaskId(String tenantId, Long taskId) {
        MoTask task = taskMapper.selectOne(new LambdaQueryWrapper<MoTask>()
                .eq(MoTask::getId, taskId)
                .eq(MoTask::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (task == null) {
            throw new BizException("生产任务单不存在");
        }
        return getByOrder(tenantId, task.getSaleOrderNo(), task.getSaleOrderKdId());
    }

    public SaleOrderVO getByOrder(String tenantId, String saleOrderNo, String saleOrderKdId) {
        if (StrUtil.isBlank(saleOrderNo) && StrUtil.isBlank(saleOrderKdId)) {
            throw new BizException("该生产任务单未关联金蝶销售订单");
        }
        KingdeeConfig config = credentialProvider.load(tenantId);
        String id = StrUtil.blankToDefault(saleOrderKdId, null);
        if (StrUtil.isBlank(id)) {
            id = findOrderId(config, saleOrderNo);
        }
        if (StrUtil.isBlank(id)) {
            throw new BizException("未找到关联的金蝶销售订单：" + saleOrderNo);
        }

        JSONObject data = kingdeeConnector.saleOrder(config).detail(id);
        if (data == null) {
            throw new BizException("金蝶销售订单详情无数据：" + saleOrderNo);
        }
        return toVO(data);
    }

    /**
     * 官方列表接口用 bill_no 精确过滤单据编码（该接口无 search 参数）
     */
    private String findOrderId(KingdeeConfig config, String saleOrderNo) {
        JSONObject data = kingdeeConnector.saleOrder(config).query(saleOrderNo, 1, 10);
        JSONArray rows = data == null ? null : data.getJSONArray("rows");
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        String firstId = null;
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String rowId = firstNotBlank(row, "id", "kd_id");
            if (StrUtil.isBlank(rowId)) {
                continue;
            }
            if (firstId == null) {
                firstId = rowId;
            }
            String billNo = firstNotBlank(row, "bill_no", "number", "bill_number", "sorder_no");
            if (billNo != null && billNo.equalsIgnoreCase(saleOrderNo)) {
                return rowId;
            }
        }
        return firstId;
    }

    private SaleOrderVO toVO(JSONObject data) {
        SaleOrderVO vo = new SaleOrderVO();
        vo.setId(firstNotBlank(data, "id", "kd_id"));
        vo.setBillNo(firstNotBlank(data, "bill_no", "number", "bill_number", "sorder_no"));
        vo.setBillDate(parseDate(firstValue(data, "bill_date", "date", "order_date")));
        vo.setCustomerName(firstNotBlank(data, "customer_name", "cust_name", "customer", "customer_id"));
        vo.setDeptName(firstNotBlank(data, "dept_name", "department_name"));
        vo.setEmpName(firstNotBlank(data, "emp_name", "employee_name", "salesman_name"));
        vo.setBillStatus(firstNotBlank(data, "bill_status", "status"));
        vo.setBillCloseState(firstNotBlank(data, "bill_close_state", "close_state"));
        vo.setRemark(firstNotBlank(data, "remark", "comment", "description"));
        vo.setTotalAmount(firstDecimal(data, "total_amount", "amount", "bill_amount", "sum_amount"));

        JSONArray entries = null;
        for (String key : new String[]{"material_entity", "sal_order_entry", "entry_entity", "order_entry", "items"}) {
            Object candidate = data.get(key);
            if (candidate instanceof JSONArray array) {
                entries = array;
                break;
            }
        }
        List<SaleOrderItemVO> items = new ArrayList<>();
        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
                JSONObject entry = entries.getJSONObject(i);
                if (entry == null) {
                    continue;
                }
                SaleOrderItemVO item = new SaleOrderItemVO();
                item.setMaterialNumber(firstNotBlank(entry, "material_number", "outside_material_number"));
                item.setMaterialName(firstNotBlank(entry, "material_name", "outside_material_name"));
                item.setMaterialModel(firstNotBlank(entry, "material_model"));
                item.setColorText(firstNotBlank(entry, "aux_name1", "aux_prop_name"));
                item.setSizeText(firstNotBlank(entry, "aux_name2"));
                item.setQty(firstDecimal(entry, "qty", "base_qty"));
                item.setSettleQty(firstDecimal(entry, "out_qty", "real_out_qty"));
                item.setUnitName(firstNotBlank(entry, "unit_name", "base_unit_name"));
                item.setPrice(firstDecimal(entry, "tax_price", "price"));
                item.setAmount(firstDecimal(entry, "all_amount", "amount"));
                item.setStockName(firstNotBlank(entry, "stock_name"));
                item.setDeliveryDate(parseDate(firstValue(entry, "delivery_date")));
                item.setRemark(firstNotBlank(entry, "comment"));
                items.add(item);
            }
        }
        vo.setItems(items);
        return vo;
    }

    private String firstNotBlank(JSONObject json, String... keys) {
        Object value = firstValue(json, keys);
        return value == null ? null : String.valueOf(value);
    }

    private Object firstValue(JSONObject json, String... keys) {
        if (json == null) {
            return null;
        }
        for (String key : keys) {
            Object value = json.get(key);
            if (value != null && StrUtil.isNotBlank(String.valueOf(value))) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal firstDecimal(JSONObject json, String... keys) {
        Object value = firstValue(json, keys);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return LocalDate.ofInstant(Instant.ofEpochMilli(number.longValue()), ZoneId.systemDefault());
        }
        String text = String.valueOf(value).trim();
        if (text.length() > 10) {
            text = text.substring(0, 10);
        }
        try {
            return LocalDate.parse(text);
        } catch (Exception e) {
            return null;
        }
    }
}
