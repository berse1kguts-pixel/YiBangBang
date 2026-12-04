package com.ybb.mes.tenant.quality.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.CodeConstants;
import com.ybb.mes.common.enums.QcCategory;
import com.ybb.mes.common.constant.QcConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.quality.mapper.QcItemMapper;
import com.ybb.mes.tenant.quality.model.dto.QcItemSaveReq;
import com.ybb.mes.tenant.quality.model.entity.QcItem;
import com.ybb.mes.tenant.quality.service.QcItemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class QcItemServiceImpl implements QcItemService {

    private final QcItemMapper qcItemMapper;
    private final com.ybb.mes.tenant.system.service.CodeSequenceService codeSequenceService;

    @Override
    public PageResult<QcItem> page(long current, long size, String keyword, String category, String defectGrade, Integer status) {
        String tenantId = AuthContext.tenantId();
        // 自动注入兜底：如果该租户下没有任何质检项，自动写入 16 项制衣行业通用预设
        initPresetsIfEmpty(tenantId);

        IPage<QcItem> page = qcItemMapper.selectPage(new Page<>(current, size),
                Wrappers.<QcItem>lambdaQuery()
                        .eq(QcItem::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(QcItem::getItemCode, keyword)
                                .or().like(QcItem::getItemName, keyword)
                                .or().like(QcItem::getStandardDesc, keyword))
                        .and(StrUtil.isNotBlank(category), w -> w.eq(QcItem::getCategory, category)
                                .or().likeRight(QcItem::getCategory, category)
                                .or().likeRight(category.length() >= 3, QcItem::getCategory, category.substring(0, Math.min(category.length(), 4))))
                        .eq(StrUtil.isNotBlank(defectGrade), QcItem::getDefectGrade, defectGrade)
                        .eq(status != null, QcItem::getStatus, status)
                        .orderByAsc(QcItem::getSortNo)
                        .orderByDesc(QcItem::getId));
        return PageResult.of(page);
    }

    @Override
    public List<QcItem> listByCategory(String category) {
        String tenantId = AuthContext.tenantId();
        initPresetsIfEmpty(tenantId);

        return qcItemMapper.selectList(Wrappers.<QcItem>lambdaQuery()
                .eq(QcItem::getTenantId, tenantId)
                .and(StrUtil.isNotBlank(category), w -> w.eq(QcItem::getCategory, category)
                        .or().likeRight(QcItem::getCategory, category)
                        .or().likeRight(category.length() >= 3, QcItem::getCategory, category.substring(0, Math.min(category.length(), 4))))
                .eq(QcItem::getStatus, QcConstants.DEFAULT_ENABLED_STATUS)
                .orderByAsc(QcItem::getSortNo)
                .orderByDesc(QcItem::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(QcItemSaveReq req) {
        String tenantId = AuthContext.tenantId();
        String itemCode = req.getItemCode();
        if (StrUtil.isBlank(itemCode)) {
            String cat = StrUtil.isNotBlank(req.getCategory()) ? req.getCategory().toUpperCase() : QcConstants.DEFAULT_CATEGORY;
            if (cat.contains(QcCategory.CUT.code())) cat = QcCategory.CUT.code();
            else if (cat.contains(QcCategory.SEW.code())) cat = QcCategory.SEW.code();
            else if (cat.contains(QcCategory.PACK.code())) cat = QcCategory.PACK.code();
            else if (cat.contains(QcCategory.IRON.code())) cat = QcCategory.IRON.code();
            else if (cat.contains(QcCategory.SAFE.code())) cat = QcCategory.SAFE.code();

            itemCode = codeSequenceService.nextCode(tenantId, CodeConstants.BIZ_QC_ITEM, cat + "_QC");
        }

        Long count = qcItemMapper.selectCount(Wrappers.<QcItem>lambdaQuery()
                .eq(QcItem::getTenantId, tenantId)
                .eq(QcItem::getItemCode, itemCode));
        if (count > 0) {
            throw new BizException("质检项编码已存在: " + itemCode);
        }

        QcItem item = new QcItem();
        item.setTenantId(tenantId);
        item.setItemCode(itemCode);
        item.setItemName(req.getItemName());
        item.setCategory(req.getCategory());
        item.setCheckMethod(StrUtil.blankToDefault(req.getCheckMethod(), QcConstants.DEFAULT_CHECK_METHOD));
        item.setStandardDesc(req.getStandardDesc());
        item.setDefectGrade(StrUtil.blankToDefault(req.getDefectGrade(), QcConstants.GRADE_MAJOR));
        item.setSortNo(req.getSortNo() != null ? req.getSortNo() : 100);
        item.setStatus(req.getStatus() != null ? req.getStatus() : QcConstants.DEFAULT_ENABLED_STATUS);
        item.setRemark(req.getRemark());
        qcItemMapper.insert(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, QcItemSaveReq req) {
        String tenantId = AuthContext.tenantId();
        QcItem item = qcItemMapper.selectOne(Wrappers.<QcItem>lambdaQuery()
                .eq(QcItem::getId, id)
                .eq(QcItem::getTenantId, tenantId));
        if (item == null) {
            throw new BizException("质检项不存在");
        }

        if (StrUtil.isNotBlank(req.getItemCode()) && !req.getItemCode().equals(item.getItemCode())) {
            Long count = qcItemMapper.selectCount(Wrappers.<QcItem>lambdaQuery()
                    .eq(QcItem::getTenantId, tenantId)
                    .eq(QcItem::getItemCode, req.getItemCode())
                    .ne(QcItem::getId, id));
            if (count > 0) {
                throw new BizException("质检项编码已被占用: " + req.getItemCode());
            }
            item.setItemCode(req.getItemCode());
        }

        item.setItemName(req.getItemName());
        item.setCategory(req.getCategory());
        item.setCheckMethod(StrUtil.blankToDefault(req.getCheckMethod(), item.getCheckMethod()));
        item.setStandardDesc(req.getStandardDesc());
        item.setDefectGrade(StrUtil.blankToDefault(req.getDefectGrade(), item.getDefectGrade()));
        if (req.getSortNo() != null) {
            item.setSortNo(req.getSortNo());
        }
        if (req.getStatus() != null) {
            item.setStatus(req.getStatus());
        }
        item.setRemark(req.getRemark());
        qcItemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id, Integer status) {
        String tenantId = AuthContext.tenantId();
        QcItem item = qcItemMapper.selectOne(Wrappers.<QcItem>lambdaQuery()
                .eq(QcItem::getId, id)
                .eq(QcItem::getTenantId, tenantId));
        if (item == null) {
            throw new BizException("质检项不存在");
        }
        item.setStatus(status != null && status == 1 ? 1 : 0);
        qcItemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        qcItemMapper.delete(Wrappers.<QcItem>lambdaQuery()
                .eq(QcItem::getId, id)
                .eq(QcItem::getTenantId, tenantId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPresetItems() {
        String tenantId = AuthContext.tenantId();
        // 插入缺失的预设项
        List<QcItem> presets = buildPresetList(tenantId);
        for (QcItem p : presets) {
            Long c = qcItemMapper.selectCount(Wrappers.<QcItem>lambdaQuery()
                    .eq(QcItem::getTenantId, tenantId)
                    .eq(QcItem::getItemCode, p.getItemCode()));
            if (c == 0) {
                qcItemMapper.insert(p);
            }
        }
    }

    private synchronized void initPresetsIfEmpty(String tenantId) {
        if (StrUtil.isBlank(tenantId)) return;
        try {
            Long count = qcItemMapper.selectCount(Wrappers.<QcItem>lambdaQuery().eq(QcItem::getTenantId, tenantId));
            if (count == 0) {
                List<QcItem> presets = buildPresetList(tenantId);
                for (QcItem item : presets) {
                    qcItemMapper.insert(item);
                }
                log.info("[QC] 成功为租户 {} 初始化 16 项制衣标准质检预设", tenantId);
            }
        } catch (Exception e) {
            log.warn("[QC] 初始化租户预设异常(可能表未建或已并发生效): {}", e.getMessage());
        }
    }

    private List<QcItem> buildPresetList(String tenantId) {
        List<QcItem> list = new ArrayList<>();
        list.add(newItem(tenantId, "CUT_EDGE", "裁片刀口与层差", "CUTTING", "RULER", "上下层裁片层差不超过2mm，对位刀口清晰对齐吻合", "MAJOR", 10, "裁床开裁与验片关键项"));
        list.add(newItem(tenantId, "CUT_FLAW", "裁片抽纱/破损/疵点", "CUTTING", "VISUAL", "裁片表面无断纱、跳纱、破洞与明显织疵", "MAJOR", 20, "拉布配料检验"));
        list.add(newItem(tenantId, "CUT_COLOR", "同批/同扎色差与顺向", "CUTTING", "VISUAL", "同件裁片倒顺毛一致，条格对齐，同扎裁片无阴阳色差", "MAJOR", 30, "裁床验片项"));
        list.add(newItem(tenantId, "CUT_SIZE", "裁片关键部位尺寸", "CUTTING", "RULER", "裁片衣长、胸围、领圈与样板吻合，公差<=1.5mm", "MAJOR", 40, "样板核对项"));
        
        list.add(newItem(tenantId, "SEW_STITCH", "跳针、断线、浮线", "SEWING", "VISUAL", "线迹平服紧密，针距均匀(3cm内12-14针)，无跳针、脱线、浮线", "MAJOR", 50, "流水线缝制首要控制项"));
        list.add(newItem(tenantId, "SEW_JOINT", "接线不良与毛头外露", "SEWING", "VISUAL", "接线回针倒针牢固，线头隐藏于止口内，止口毛头不外露", "MINOR", 60, "缝制工艺细节"));
        list.add(newItem(tenantId, "SEW_SYMMETRY", "左右对称与领口门襟偏斜", "SEWING", "VISUAL", "领头平服圆顺无波浪，左右袖长对称偏差<=3mm，下摆对称平齐", "MAJOR", 70, "成衣外观对称性"));
        list.add(newItem(tenantId, "SEW_SEAM", "止口不匀与走线歪斜", "SEWING", "RULER", "止口宽窄一致，明线走线顺直平齐，接缝无起皱扭拧", "MINOR", 80, "缝纫工艺外观"));
        list.add(newItem(tenantId, "SEW_STRETCH", "弹力缝线拉伸牢度", "SEWING", "HAND", "领口、下摆及袖口拉伸至极限缝线不断裂，回弹良好", "MAJOR", 90, "拉伸牢度手感"));
        
        list.add(newItem(tenantId, "IRON_SHINE", "整烫极光与烫黄烫焦", "IRONING", "VISUAL", "面料表面无压光亮痕、无变色泛黄、无灼伤损伤", "MAJOR", 100, "整烫外观要求"));
        list.add(newItem(tenantId, "IRON_CREASE", "死褶与整烫不平整", "IRONING", "VISUAL", "成衣整烫平服定型，各接缝骨位烫开，无死褶倒折", "MINOR", 110, "整烫定型"));
        list.add(newItem(tenantId, "IRON_WATER", "水渍与蒸汽喷水痕", "IRONING", "VISUAL", "衣身干爽无水迹、水晕印，无蒸汽滴水污斑", "MINOR", 120, "整烫洁净度"));
        
        list.add(newItem(tenantId, "PACK_THREAD", "残留线头修剪", "PACKING", "VISUAL", "成衣内外残线彻底修剪净，允许线头长度<=5mm且不超过3处", "MINOR", 130, "查衫后道线头"));
        list.add(newItem(tenantId, "PACK_LABEL", "吊牌/洗水唛/尺码标匹配", "PACKING", "VISUAL", "主标、洗水唛、合格证吊牌三标齐全且尺码款号一致，位置端正", "MAJOR", 140, "辅料与标签核对"));
        list.add(newItem(tenantId, "PACK_CLEAN", "成衣油污与粉迹残存", "PACKING", "VISUAL", "成衣表面洁净，无裁床划粉、机油印、脏污痕迹", "MAJOR", 150, "包装入袋前外观"));
        
        list.add(newItem(tenantId, "SAFE_NEEDLE", "金属断针与异物检针", "SAFETY", "INSTRUMENT", "经检针机全数过机无金属异物报警，严防断针残留，一票否决", "CRITICAL", 160, "欧美及内外销核心安全红线"));
        return list;
    }

    private QcItem newItem(String tenantId, String code, String name, String cat, String method, String desc, String grade, int sort, String remark) {
        QcItem it = new QcItem();
        it.setTenantId(tenantId);
        it.setItemCode(code);
        it.setItemName(name);
        it.setCategory(cat);
        it.setCheckMethod(method);
        it.setStandardDesc(desc);
        it.setDefectGrade(grade);
        it.setSortNo(sort);
        it.setStatus(1);
        it.setRemark(remark);
        return it;
    }
}
