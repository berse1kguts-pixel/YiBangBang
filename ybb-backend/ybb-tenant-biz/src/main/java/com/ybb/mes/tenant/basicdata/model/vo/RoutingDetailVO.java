package com.ybb.mes.tenant.basicdata.model.vo;

import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutingDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private MdRouting routing;
    private List<MdRoutingStep> steps;
}
