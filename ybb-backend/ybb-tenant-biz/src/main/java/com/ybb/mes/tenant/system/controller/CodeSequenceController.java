package com.ybb.mes.tenant.system.controller;

import com.ybb.mes.common.result.R;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "统一业务编码颁发服务")
@RestController
@RequestMapping("/api/tenant/system/code")
@RequiredArgsConstructor
public class CodeSequenceController {

    private final CodeSequenceService codeSequenceService;

    @Operation(summary = "通过CAS统一颁发单租户唯一业务编码")
    @GetMapping("/next")
    public R<String> nextCode(
            @RequestParam(defaultValue = "COMMON") String bizType,
            @RequestParam(defaultValue = "CODE") String prefix,
            @RequestParam(defaultValue = "3") int length
    ) {
        String code = codeSequenceService.nextCode(bizType, prefix);
        return R.ok(code);
    }
}
