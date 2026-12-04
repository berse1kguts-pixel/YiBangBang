package com.ybb.mes.tenant.outsource.model.vo;

import com.ybb.mes.tenant.outsource.model.entity.OutsourceDispatch;
import lombok.Data;

import java.util.List;

/**
 * 委外单详情：单头 + 扎包明细 + 回收单列表。
 */
@Data
public class OutsourceOrderDetailVO {

    private OutsourceOrderVO order;

    private List<OutsourceDispatch> items;

    private List<OutsourceReturnVO> returns;
}
