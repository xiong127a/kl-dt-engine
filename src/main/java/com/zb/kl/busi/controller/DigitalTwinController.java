package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSON;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.common.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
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
        log.info("Create digitalTwin info = {}", JSON.toJSON(map));

        Object flowId = map.get("flowId");
        Object twinId = map.get("twinId");

        if (null == flowId || null == twinId) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin create digital twin, flowId = [{}], modelId = [{}]", flowId, twinId);

        boolean result = digitalTwinService.createDigitalTwin(Convert.toStr(flowId), Convert.toStr(twinId));

        log.info("dolphin create digital twin finished ,result = {}!", result);

        return Response.success(result);
    }

    @RequestMapping("/destroy")
    public Response<Boolean> destroyDigitalTwin(@RequestBody Map<String, Object> map) {
        Object flowId = map.get("flowId");
        Object twinId = map.get("twinId");

        if (null == flowId || null == twinId) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin destroy digital twin, flowId = [{}], modelId = [{}]", flowId, twinId);

        boolean result = digitalTwinService.destroyDigitalTwin(Convert.toStr(flowId), Convert.toStr(twinId));

        log.info("dolphin destroy digital twin finished, digital twin id = {} flowId = {}", twinId, flowId);

        return Response.success(result);
    }

    @RequestMapping("/destroyAspectModel")
    public Response<Boolean> destroyAspectModel(String aspectModelId) {

        if (null == aspectModelId) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin destroy aspect model, aspectModelId = [{}]", aspectModelId);

        boolean result = digitalTwinService.destroyAspectModel(aspectModelId);

        log.info("dolphin destroy aspect model finished, aspectModelId id = {} ", aspectModelId);

        return Response.success(result);
    }

    @RequestMapping("/offLine")
    public Response<Boolean> offLine(@RequestBody Map<String, Object> map) {
        Object flowId = map.get("flowId");
        Object twinId = map.get("twinId");

        if (null == flowId || null == twinId) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin offLine digital twin, flowId = [{}], modelId = [{}]", flowId, twinId);

        boolean result = digitalTwinService.offLineDigitalTwin(Convert.toStr(flowId), Convert.toStr(twinId));

        log.info("dolphin offLine digital twin finished, result = [{}] !", result);

        return Response.success(result);
    }

    @RequestMapping("/testCreate/{flowId}")
    public Response<Boolean> testCreateDigitalTwin(@RequestBody Map<String, Object> map, @PathVariable("flowId")String flowId) {
        boolean result = digitalTwinService.createDigitalTwin(map,flowId);

        return Response.success(result);
    }
}
