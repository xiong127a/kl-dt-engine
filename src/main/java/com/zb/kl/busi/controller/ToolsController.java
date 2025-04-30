package com.zb.kl.busi.controller;

import com.zb.kl.common.APIResponse;
import com.zb.kl.kldtskeleton.parser.managers.InternalAiToolsManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * 工具
 *
 * @author qianyue
 * @since 2025-04-25
 */
@Slf4j
@Tag(name = "工具",description = "工具")
@RestController
@RequestMapping("/tools")
public class ToolsController {

    @Operation(summary = "列表（内置）", description = "工具列表（内置）")
    @GetMapping(value = "/list")
    public APIResponse<Object> list() {
        return APIResponse.success(InternalAiToolsManager.getInstance().values());
    }
}
