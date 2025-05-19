package com.zb.kl.refine;

import com.google.common.base.Stopwatch;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.refine.service.RefineDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @date 2025/4/10 14:47
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Tag(name = "数据处理模块")
@RestController
@RequestMapping("/refine")
@Slf4j
@RequiredArgsConstructor
public class RefineDataController {
    private final RefineDataService refineDataService;

    @Operation(summary = "填充 DIGITAL_TWIN_ENTITY 表中血缘字段lineagesPath值")
    @GetMapping("/fillLineagesPath")
    public Response<String> fillLineagesPath() {
        Stopwatch started = Stopwatch.createStarted();
        log.info("开始填充 DIGITAL_TWIN_ENTITY 表中血缘字段lineagesPath值");

        try {
            refineDataService.fillLineagesPath();

            Stopwatch stop = started.stop();
            log.info("DIGITAL_TWIN_ENTITY 表中血缘字段lineagesPath值填充完毕，共计耗时[{}]", stop);

            return Response.success(String.format("DIGITAL_TWIN_ENTITY 表中血缘字段lineagesPath值填充完毕，共计耗时[%s]", stop));
        } catch (Exception e) {
            log.error("填充 DIGITAL_TWIN_ENTITY 表中血缘字段lineagesPath值失败", e);
            return Response.failure(e.getMessage());
        }
    }

}
