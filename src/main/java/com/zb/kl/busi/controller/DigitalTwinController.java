package com.zb.kl.busi.controller;

import com.google.common.collect.Maps;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.common.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * @date 2024/1/24 11:23
 * @author chenghuikang
 * @version 1.0
 * @description dolphin调用创建孪生体控制器
 **/

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/digitalTwin")
public class DigitalTwinController {
    private final DigitalTwinService digitalTwinService;

    @RequestMapping("/create")
    public Response<Boolean> createDigitalTwin(@RequestParam String flowId, @RequestParam String twinId) {
        log.info("dolphin create digital twin, flowId = [{}], modelId = [{}]", flowId, twinId);

        boolean result = digitalTwinService.createDigitalTwin(flowId, twinId);

        log.info("dolphin create digital twin finished, digital twin id = {} provider service url = {}", twinId, "url");

        return Response.build(result);
    }

    @RequestMapping("/destroy")
    public Response<Boolean> destroyDigitalTwin(@RequestParam String flowId, @RequestParam String twinId) {
        log.info("dolphin destroy digital twin, flowId = [{}], modelId = [{}]", flowId, twinId);

        boolean result = digitalTwinService.destroyDigitalTwin(flowId, twinId);

        log.info("dolphin create digital twin finished, digital twin id = {} provider service url = {}", twinId, "url");

        return Response.build(result);
    }
}
