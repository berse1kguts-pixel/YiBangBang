package com.ybb.mes.tenant.basicdata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.routing.entity.MdProcess;
import com.ybb.mes.common.routing.entity.MdProcessCategory;
import com.ybb.mes.common.routing.entity.MdRouting;
import com.ybb.mes.common.routing.entity.MdRoutingStep;
import com.ybb.mes.common.routing.mapper.MdProcessCategoryMapper;
import com.ybb.mes.common.routing.mapper.MdProcessMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingMapper;
import com.ybb.mes.common.routing.mapper.MdRoutingStepMapper;
import com.ybb.mes.common.enums.WorkSection;
import com.ybb.mes.tenant.basicdata.model.dto.ProcessSaveDTO;
import com.ybb.mes.tenant.basicdata.model.dto.RoutingStepsSaveDTO;
import com.ybb.mes.tenant.basicdata.service.ProcessConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessConfigServiceImpl implements ProcessConfigService {

    private final MdProcessCategoryMapper processCategoryMapper;
    private final MdProcessMapper processMapper;
    private final MdRoutingMapper routingMapper;
    private final MdRoutingStepMapper routingStepMapper;
    private final com.ybb.mes.tenant.system.service.CodeSequenceService codeSequenceService;

    @Override
    public List<MdProcessCategory> getCategories(String tenantId) {
        return processCategoryMapper.selectList(
                new LambdaQueryWrapper<MdProcessCategory>()
                        .eq(MdProcessCategory::getTenantId, tenantId)
                        .orderByAsc(MdProcessCategory::getSortNo)
                        .orderByAsc(MdProcessCategory::getId)
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveCategory(String tenantId, MdProcessCategory category) {
        if (category == null || category.getCategoryCode() == null || category.getCategoryCode().isBlank()) {
            throw new BizException("工艺大类编码不能为空");
        }
        if (category.getCategoryName() == null || category.getCategoryName().isBlank()) {
            throw new BizException("工艺大类名称不能为空");
        }
        category.setTenantId(tenantId);
        if (category.getSortNo() == null) {
            category.setSortNo(0);
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }

        if (category.getId() == null) {
            Long count = processCategoryMapper.selectCount(
                    new LambdaQueryWrapper<MdProcessCategory>()
                            .eq(MdProcessCategory::getTenantId, tenantId)
                            .eq(MdProcessCategory::getCategoryCode, category.getCategoryCode().trim())
            );
            if (count > 0) {
                throw new BizException("工艺大类编码 [" + category.getCategoryCode() + "] 已存在");
            }
            category.setCreatedTime(LocalDateTime.now());
            category.setUpdatedTime(LocalDateTime.now());
            processCategoryMapper.insert(category);
        } else {
            category.setUpdatedTime(LocalDateTime.now());
            processCategoryMapper.updateById(category);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(String tenantId, Long categoryId) {
        if (categoryId == null) return;
        Long processCount = processMapper.selectCount(
                new LambdaQueryWrapper<MdProcess>()
                        .eq(MdProcess::getTenantId, tenantId)
                        .eq(MdProcess::getCategoryId, categoryId)
        );
        if (processCount > 0) {
            throw new BizException("该工艺大类下尚有 " + processCount + " 道工序，请先删除或转移工序后再删除大类");
        }
        processCategoryMapper.delete(
                new LambdaQueryWrapper<MdProcessCategory>()
                        .eq(MdProcessCategory::getTenantId, tenantId)
                        .eq(MdProcessCategory::getId, categoryId)
        );
    }

    @Override
    public List<MdProcess> getProcesses(String tenantId, Long categoryId, Boolean includeDisabled) {
        LambdaQueryWrapper<MdProcess> wrapper = new LambdaQueryWrapper<MdProcess>()
                .eq(MdProcess::getTenantId, tenantId);
        if (categoryId != null) {
            wrapper.eq(MdProcess::getCategoryId, categoryId);
        }
        if (includeDisabled == null || !includeDisabled) {
            wrapper.eq(MdProcess::getStatus, 1);
        }
        wrapper.orderByAsc(MdProcess::getSortNo).orderByAsc(MdProcess::getId);
        List<MdProcess> list = processMapper.selectList(wrapper);
        if (list.isEmpty()) {
            return list;
        }

        List<MdProcessCategory> categories = getCategories(tenantId);
        Map<Long, MdProcessCategory> categoryMap = categories.stream()
                .collect(Collectors.toMap(MdProcessCategory::getId, c -> c, (a, b) -> a));
        for (MdProcess p : list) {
            MdProcessCategory cat = categoryMap.get(p.getCategoryId());
            if (cat != null) {
                p.setCategoryName(cat.getCategoryName());
                p.setCategoryCode(cat.getCategoryCode());
            }
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveProcess(String tenantId, ProcessSaveDTO dto) {
        if (dto == null) {
            throw new BizException("工序参数不能为空");
        }
        if (dto.getCategoryId() == null) {
            throw new BizException("所属工艺大类不能为空");
        }
        String processCode = dto.getProcessCode();
        if (processCode == null || processCode.trim().isEmpty()) {
            MdProcessCategory cat = processCategoryMapper.selectById(dto.getCategoryId());
            String prefix = (cat != null && cat.getCategoryCode() != null && !cat.getCategoryCode().trim().isEmpty())
                    ? cat.getCategoryCode().trim().toUpperCase() : "PROC";
            processCode = codeSequenceService.nextCode(tenantId, "PROCESS", prefix);
        } else {
            processCode = processCode.trim();
        }

        if (dto.getProcessName() == null || dto.getProcessName().isBlank()) {
            throw new BizException("工序名称不能为空");
        }

        MdProcess entity = MdProcess.builder()
                .id(dto.getId())
                .tenantId(tenantId)
                .categoryId(dto.getCategoryId())
                .processCode(processCode)
                .processName(dto.getProcessName().trim())
                .stdManHour(dto.getStdManHour() != null ? dto.getStdManHour() : BigDecimal.ZERO)
                .piecePrice(dto.getPiecePrice() != null ? dto.getPiecePrice() : BigDecimal.ZERO)
                .qcItemCodes(dto.getQcItemCodes())
                .sortNo(dto.getSortNo() != null ? dto.getSortNo() : 0)
                .status(dto.getStatus() != null ? dto.getStatus() : 1)
                .remark(dto.getRemark())
                .build();

        if (entity.getId() == null) {
            Long count = processMapper.selectCount(
                    new LambdaQueryWrapper<MdProcess>()
                            .eq(MdProcess::getTenantId, tenantId)
                            .eq(MdProcess::getProcessCode, entity.getProcessCode())
            );
            if (count > 0) {
                throw new BizException("工序编码 [" + entity.getProcessCode() + "] 已存在");
            }
            entity.setCreatedTime(LocalDateTime.now());
            entity.setUpdatedTime(LocalDateTime.now());
            processMapper.insert(entity);
        } else {
            entity.setUpdatedTime(LocalDateTime.now());
            processMapper.updateById(entity);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProcess(String tenantId, Long processId) {
        if (processId == null) return;
        Long refCount = routingStepMapper.selectCount(
                new LambdaQueryWrapper<MdRoutingStep>()
                        .eq(MdRoutingStep::getTenantId, tenantId)
                        .eq(MdRoutingStep::getProcessId, processId)
        );
        if (refCount > 0) {
            // 已被历史路线引用，软停用，不物理删
            MdProcess update = new MdProcess();
            update.setId(processId);
            update.setStatus(0);
            update.setUpdatedTime(LocalDateTime.now());
            processMapper.updateById(update);
            log.info("工序 [{}] 已被 {} 条路线引用，执行软停用处理", processId, refCount);
        } else {
            processMapper.delete(
                    new LambdaQueryWrapper<MdProcess>()
                            .eq(MdProcess::getTenantId, tenantId)
                            .eq(MdProcess::getId, processId)
            );
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initDefaultProcess(String tenantId) {
        List<MdProcessCategory> cats = getCategories(tenantId);
        Map<String, Long> codeToCatId = cats.stream()
                .collect(Collectors.toMap(MdProcessCategory::getCategoryCode, MdProcessCategory::getId, (a, b) -> a));

        if (!codeToCatId.containsKey(WorkSection.CUT.code())) {
            MdProcessCategory cut = MdProcessCategory.builder()
                    .tenantId(tenantId).categoryCode(WorkSection.CUT.code()).categoryName("裁剪").icon("scissor").sortNo(10).status(1).build();
            processCategoryMapper.insert(cut);
            codeToCatId.put(WorkSection.CUT.code(), cut.getId());
        }
        if (!codeToCatId.containsKey(WorkSection.SEW.code())) {
            MdProcessCategory sew = MdProcessCategory.builder()
                    .tenantId(tenantId).categoryCode(WorkSection.SEW.code()).categoryName("缝制").icon("skin").sortNo(20).status(1).build();
            processCategoryMapper.insert(sew);
            codeToCatId.put(WorkSection.SEW.code(), sew.getId());
        }
        if (!codeToCatId.containsKey(WorkSection.PACK.code())) {
            MdProcessCategory pack = MdProcessCategory.builder()
                    .tenantId(tenantId).categoryCode(WorkSection.PACK.code()).categoryName("包装").icon("archive").sortNo(30).status(1).build();
            processCategoryMapper.insert(pack);
            codeToCatId.put(WorkSection.PACK.code(), pack.getId());
        }

        // 预置工序：[0]大类, [1]编码, [2]名称, [3]工时秒, [4]单价元, [5]是否质检点, [6]排序, [7]关联质检项, [8]工艺规范与作业指导
        String[][] defaults = {
                {"CUT", "CUT_MAIN", "裁床拉布与主料裁剪", "180", "1.2000", "1", "10", "CUT_FLAW,CUT_EDGE,CUT_COLOR,CUT_SIZE", "严格核对唛架排版，拉布张力均匀平整无褶皱；裁刀保持锋利垂直，样片切口光滑无毛边，对称裁片左右公差≤1.5mm；裁片分包整齐并贴牢菲票。"},
                {"SEW", "SEW_COLLAR", "领口罗纹与主标拼缝", "120", "0.8000", "0", "20", "", "采用四线拷边机拼缝，针距3cm 13-14针；领圈吃势均匀无起扭变形，拼缝缝头朝后；主标对准后领正中居中车缝，外露端正无歪斜。"},
                {"SEW", "SEW_SHOULDER", "前后片肩缝拼接与压线", "150", "0.9500", "0", "30", "", "前后片肩缝内嵌0.5cm透明防拉伸弹力带（防变形带），拼缝缝头倒向后片并压双针0.6cm链缝，起止针必须回针锁结牢固。"},
                {"SEW", "SEW_SLEEVE", "袖片缝合与袖口卷边", "200", "1.3000", "0", "40", "", "袖山顶点与肩缝对位准确，袖窿吃量分布自然圆顺；袖口采用双针密拷或折边2.0cm压线，针迹顺直平整，接头重叠针距1.0cm。"},
                {"SEW", "SEW_BODY", "大身侧缝合体拼缝", "180", "1.1000", "0", "50", "", "侧缝拼缝严格对齐下摆与袖底十字接缝，高低错位≤1.0mm；水洗唛按工艺要求夹入左侧下摆上方8-10cm处，缝线顺直无波浪起拱。"},
                {"SEW", "SEW_HEM", "下摆双针卷边与锁边", "140", "0.9000", "0", "60", "", "底摆均匀向上折边2.5cm，使用三针五线或双针绷缝压边；线迹松紧适度保证弹力伸长率，下摆平服无翻卷翘起、漏针及脱线。"},
                {"PACK", "PACK_IRON", "成衣大身立体整烫", "120", "0.7500", "0", "70", "", "根据面料克重调节蒸汽温度140-150℃；先烫小部位再烫大身，领口平服、两肩挺括；严禁产生极光、水渍及死褶，烫后充分冷却透气。"},
                {"PACK", "PACK_FINAL", "线头修剪与终检包装", "160", "0.9000", "1", "80", "PACK_THREAD,PACK_LABEL,PACK_CLEAN,SAFE_NEEDLE", "全面修剪成衣内外残留线头（线头长度≤3mm）；核对主标、水洗唛与吊牌三标尺码货号一致；100%全数过检针机确认无断针；按规折叠入OPP袋平整封口。"}
        };

        for (String[] def : defaults) {
            String catCode = def[0];
            String pCode = def[1];
            MdProcess exist = processMapper.selectOne(
                    new LambdaQueryWrapper<MdProcess>()
                            .eq(MdProcess::getTenantId, tenantId)
                            .eq(MdProcess::getProcessCode, pCode)
                            .last("LIMIT 1")
            );
            if (exist == null) {
                MdProcess p = MdProcess.builder()
                        .tenantId(tenantId)
                        .categoryId(codeToCatId.get(catCode))
                        .processCode(pCode)
                        .processName(def[2])
                        .stdManHour(new BigDecimal(def[3]))
                        .piecePrice(new BigDecimal(def[4]))
                        .qcItemCodes(def[7])
                        .remark(def[8])
                        .sortNo(Integer.parseInt(def[6]))
                        .status(1)
                        .createdTime(LocalDateTime.now())
                        .updatedTime(LocalDateTime.now())
                        .build();
                processMapper.insert(p);
            } else if (exist.getRemark() == null || exist.getRemark().trim().isEmpty()) {
                exist.setRemark(def[8]);
                if (exist.getQcItemCodes() == null || exist.getQcItemCodes().trim().isEmpty()) {
                    exist.setQcItemCodes(def[7]);
                }
                exist.setUpdatedTime(LocalDateTime.now());
                processMapper.updateById(exist);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRoutingSteps(String tenantId, RoutingStepsSaveDTO dto) {
        if (dto == null || dto.getRoutingId() == null) {
            throw new BizException("工艺路线ID不能为空");
        }
        MdRouting routing = routingMapper.selectOne(
                new LambdaQueryWrapper<MdRouting>()
                        .eq(MdRouting::getTenantId, tenantId)
                        .eq(MdRouting::getId, dto.getRoutingId())
        );
        if (routing == null) {
            throw new BizException("未找到对应的工艺路线: " + dto.getRoutingId());
        }

        // 1. 先删原步骤
        routingStepMapper.delete(
                new LambdaQueryWrapper<MdRoutingStep>()
                        .eq(MdRoutingStep::getTenantId, tenantId)
                        .eq(MdRoutingStep::getRoutingId, dto.getRoutingId())
        );

        List<RoutingStepsSaveDTO.StepItemDTO> steps = dto.getSteps();
        if (steps == null || steps.isEmpty()) {
            routing.setTotalStdHour(BigDecimal.ZERO);
            routing.setTotalPiecePrice(BigDecimal.ZERO);
            routing.setUpdatedTime(LocalDateTime.now());
            routingMapper.updateById(routing);
            return;
        }

        BigDecimal totalHour = BigDecimal.ZERO;
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (int i = 0; i < steps.size(); i++) {
            RoutingStepsSaveDTO.StepItemDTO item = steps.get(i);
            BigDecimal hour = item.getStdManHour() != null ? item.getStdManHour() : BigDecimal.ZERO;
            BigDecimal price = item.getPiecePrice() != null ? item.getPiecePrice() : BigDecimal.ZERO;
            totalHour = totalHour.add(hour);
            totalPrice = totalPrice.add(price);

            MdRoutingStep step = MdRoutingStep.builder()
                    .tenantId(tenantId)
                    .routingId(dto.getRoutingId())
                    .processId(item.getProcessId())
                    .categoryId(item.getCategoryId())
                    .categoryName(item.getCategoryName())
                    .stepSeq(i + 1)
                    .stepCode(item.getStepCode() != null ? item.getStepCode() : String.valueOf((i + 1) * 10))
                    .stepName(item.getStepName())
                    .stdManHour(hour)
                    .piecePrice(price)
                    .isQcPoint(item.getIsQcPoint() != null ? item.getIsQcPoint() : 0)
                    .qcItemCodes(item.getQcItemCodes())
                    .qcPlanId(item.getQcPlanId())
                    .qcPlanName(item.getQcPlanName())
                    .parallelGroup(item.getParallelGroup())
                    .materialJson(item.getMaterialJson())
                    .remark(item.getRemark())
                    .build();
            routingStepMapper.insert(step);
        }

        routing.setTotalStdHour(totalHour);
        routing.setTotalPiecePrice(totalPrice);
        routing.setUpdatedTime(LocalDateTime.now());
        routingMapper.updateById(routing);
    }
}
