package com.zb.kl.busi.controller;

import com.zb.kl.common.APIResponse;
import com.zb.kl.kldtskeleton.parser.managers.InternalAiToolsManager;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 工具
 *
 * @author qianyue
 * @since 2025-04-25
 */
@Slf4j
@Api(value = "工具",tags = "工具")
@RestController
@RequestMapping("/tools")
public class ToolsController {

    @ApiOperation(value = "列表（内置）", notes = "工具列表（内置）")
    @GetMapping(value = "/list")
    public APIResponse<Object> list() {
        return APIResponse.success(InternalAiToolsManager.getInstance().values());
    }
}
