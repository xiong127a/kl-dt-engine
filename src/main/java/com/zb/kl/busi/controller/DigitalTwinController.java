package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.common.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public Response<Boolean> createDigitalTwin(@RequestBody Map<String, Object> map) {
        Object twinName = map.get("twinName");
        Object flowId = map.get("flowId");
        Object twinId = map.get("twinId");

        if (null == twinName || null == flowId || null == twinId) {
            return Response.buildFalse("Lack Necessary Params !");
        }

        log.info("dolphin create digital twin, digitalTwinName = [{}], flowId = [{}], modelId = [{}]", twinName, flowId, twinId);

        boolean result = digitalTwinService.createDigitalTwin(Convert.toStr(twinName), Convert.toStr(flowId), Convert.toStr(twinId));

        log.info("dolphin create digital twin finished !");

        return Response.build(result);
    }

    @RequestMapping("/destroy")
    public Response<Boolean> destroyDigitalTwin(@RequestBody Map<String, Object> map) {
        Object twinName = map.get("twinName");
        Object flowId = map.get("flowId");
        Object twinId = map.get("twinId");

        if (null == twinName || null == flowId || null == twinId) {
            return Response.buildFalse("Lack Necessary Params !");
        }

        log.info("dolphin destroy digital twin, twinName = [{}], flowId = [{}], modelId = [{}]", twinName, flowId, twinId);

        boolean result = digitalTwinService.destroyDigitalTwin(Convert.toStr(twinName), Convert.toStr(flowId), Convert.toStr(twinId));

        log.info("dolphin create digital twin finished, digital twin id = {} provider service url = {}", twinId, "url");

        return Response.build(result);
    }
}
