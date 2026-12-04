package com.ybb.mes.tenant.system.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.result.R;
import com.ybb.mes.common.system.entity.SysSlogan;
import com.ybb.mes.common.system.mapper.SysSloganMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 企业端 - 工位提示语取词（只读）
 *
 * <p>提示语为平台级全局配置，由平台运营端「提示语管理」维护；
 * 工位端退出/交接班小结从启用的提示语中随机取一条展示。</p>
 */
@Tag(name = "企业端 - 工位提示语", description = "工位端退出/交接班小结随机取词（配置在平台端维护）")
@RestController
@RequestMapping("/api/tenant/slogans")
@RequiredArgsConstructor
public class TenantSloganController {

    private final SysSloganMapper sloganMapper;

    private static final String SCENE_QC = "QC_EXIT";

    @Operation(summary = "随机取一条启用提示语（工位端退出小结用）")
    @GetMapping("/random")
    public R<String> random(@RequestParam String scene) {
        List<SysSlogan> list = sloganMapper.selectList(Wrappers.<SysSlogan>lambdaQuery()
                .eq(SysSlogan::getScene, scene)
                .eq(SysSlogan::getStatus, 1)
                .orderByAsc(SysSlogan::getSortNo)
                .orderByAsc(SysSlogan::getId));
        if (list == null || list.isEmpty()) {
            return R.ok(defaultContent(scene));
        }
        return R.ok(list.get(ThreadLocalRandom.current().nextInt(list.size())).getContent());
    }

    private String defaultContent(String scene) {
        return SCENE_QC.equals(scene)
                ? "今天辛苦啦，感谢你把好每一道质量关！"
                : "今天辛苦啦，感谢你用双手赋予每一件衣服温度与品质！";
    }
}
