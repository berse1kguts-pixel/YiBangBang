package com.ybb.mes.tenant.productionline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.ProductionLineConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.productionline.mapper.ProductionLineMapper;
import com.ybb.mes.tenant.productionline.model.dto.ProductionLineSaveReq;
import com.ybb.mes.tenant.productionline.model.entity.ProductionLine;
import com.ybb.mes.tenant.productionline.service.ProductionLineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProductionLineServiceImpl implements ProductionLineService {

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$");
    private static final Pattern HOST = Pattern.compile(
            "^[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$");

    private final ProductionLineMapper productionLineMapper;

    @Override
    public PageResult<ProductionLine> page(long current, long size, String keyword, String hangerBrand, String status) {
        String tenantId = AuthContext.tenantId();
        IPage<ProductionLine> page = productionLineMapper.selectPage(new Page<>(current, size),
                Wrappers.<ProductionLine>lambdaQuery()
                        .eq(ProductionLine::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(ProductionLine::getLineCode, keyword)
                                .or().like(ProductionLine::getLineName, keyword))
                        .eq(StrUtil.isNotBlank(hangerBrand), ProductionLine::getHangerBrand, hangerBrand)
                        .eq(StrUtil.isNotBlank(status), ProductionLine::getStatus, status)
                        .orderByDesc(ProductionLine::getId));
        return PageResult.of(page);
    }

    @Override
    public List<ProductionLine> options() {
        return productionLineMapper.selectList(Wrappers.<ProductionLine>lambdaQuery()
                .eq(ProductionLine::getTenantId, AuthContext.tenantId())
                .eq(ProductionLine::getStatus, ProductionLineConstants.STATUS_ENABLED)
                .orderByAsc(ProductionLine::getLineCode));
    }

    @Override
    public void create(ProductionLineSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateCode(tenantId, req.getLineCode(), null);
        validateConfig(req);

        ProductionLine line = new ProductionLine();
        line.setTenantId(tenantId);
        apply(line, req);
        productionLineMapper.insert(line);
    }

    @Override
    public void update(Long id, ProductionLineSaveReq req) {
        String tenantId = AuthContext.tenantId();
        ProductionLine line = requireLine(tenantId, id);
        validateCode(tenantId, req.getLineCode(), id);
        validateConfig(req);

        apply(line, req);
        productionLineMapper.updateById(line);
    }

    @Override
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireLine(tenantId, id);
        productionLineMapper.deleteById(id);
    }

    private void apply(ProductionLine line, ProductionLineSaveReq req) {
        line.setLineCode(req.getLineCode().trim());
        line.setLineName(req.getLineName().trim());
        line.setHangerBrand(req.getHangerBrand().trim());
        line.setWorkshop(blankToNull(req.getWorkshop()));
        line.setLineLeader(blankToNull(req.getLineLeader()));
        line.setProtocol(StrUtil.blankToDefault(req.getProtocol(), ProductionLineConstants.PROTOCOL_TCP));
        line.setIpAddress(blankToNull(req.getIpAddress()));
        line.setPort(req.getPort());
        line.setStatus(StrUtil.blankToDefault(req.getStatus(), ProductionLineConstants.STATUS_ENABLED));
        line.setRemark(blankToNull(req.getRemark()));
    }

    private ProductionLine requireLine(String tenantId, Long id) {
        ProductionLine line = productionLineMapper.selectById(id);
        if (line == null || !tenantId.equals(line.getTenantId())) {
            throw new BizException("产线不存在");
        }
        return line;
    }

    private void validateCode(String tenantId, String lineCode, Long selfId) {
        Long count = productionLineMapper.selectCount(Wrappers.<ProductionLine>lambdaQuery()
                .eq(ProductionLine::getTenantId, tenantId)
                .eq(ProductionLine::getLineCode, lineCode.trim())
                .ne(selfId != null, ProductionLine::getId, selfId));
        if (count != null && count > 0) {
            throw new BizException("产线编码已存在");
        }
    }

    private void validateConfig(ProductionLineSaveReq req) {
        if (!ProductionLineConstants.BRANDS.contains(req.getHangerBrand().trim())) {
            throw new BizException("不支持的吊挂品牌");
        }
        String protocol = StrUtil.blankToDefault(req.getProtocol(), ProductionLineConstants.PROTOCOL_TCP);
        if (!ProductionLineConstants.PROTOCOLS.contains(protocol)) {
            throw new BizException("不支持的通信协议");
        }
        String address = blankToNull(req.getIpAddress());
        if (address != null && !IPV4.matcher(address).matches() && !HOST.matcher(address).matches()) {
            throw new BizException("服务器地址格式不正确");
        }
        if (req.getPort() != null && (req.getPort() < 1 || req.getPort() > 65535)) {
            throw new BizException("端口必须在 1-65535 之间");
        }
    }

    private static String blankToNull(String value) {
        return StrUtil.isBlank(value) ? null : value.trim();
    }
}
