package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSON;
import com.zb.kl.busi.dto.RequestParamDto;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Response;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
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
    @ApiOperation("创建孪生体")
    public Response<Object> createDigitalTwin(@RequestBody Map<String, Object> map) {
        log.info("Create digitalTwin info = {}", JSON.toJSON(map));

        Object abilityId = map.get("abilityId");
        Object processCode = map.get("processCode") == null ? map.get("flowId") : map.get("processCode");
        Object twinId = map.get("twinId");

        if (null == abilityId || null == processCode || null == twinId) {
            log.error("Lack Necessary Params !");

            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin create digital twin, abilityId = [{}], processCode = [{}], modelId = [{}], ", abilityId, processCode, twinId);

        Response<Object> result = digitalTwinService.createDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId));

        log.info("dolphin create digital twin finished ,result = {}!", result);

        return result;
    }

    @ApiOperation("销毁孪生体")
    @RequestMapping("/destroyDigitalTwin")
    public Response<Boolean> destroyDigitalTwin(@RequestBody Map<String, Object> map) {
        Object processCode = map.get("processCode");
        Object twinId = map.get("twinId");
        Object abilityId = map.get("abilityId");

        if (null == processCode || null == twinId || null == abilityId) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("dolphin destroy digital twin, processCode = [{}], modelId = [{}], abilityId [{}]", processCode, twinId, abilityId);

        boolean result = digitalTwinService.destroyDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId));

        log.info("dolphin destroy digital twin finished, digital twin id = {} processCode = {} abilityId = {}", twinId, processCode, abilityId);

        return Response.success(result);
    }

    @ApiOperation("销毁数字模型,待验证")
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

    @RequestMapping("/updateStatus")
    @ApiOperation("更新孪生体状态")
    public Response<Boolean> updateStatus(@RequestBody Map<String, Object> map) {
        Object processCode = map.get("processCode");
        Object twinId = map.get("twinId");
        Object abilityId = map.get("abilityId");
        Object status = map.get("status");


        if (null == processCode || null == twinId || null == abilityId || null == status) {
            return Response.failure("Lack Necessary Params !");
        }

        log.info("Dolphin updateStatus digital twin, processCode = [{}], modelId = [{}], abilityId = [{}], status = [{}] ", processCode, twinId, abilityId, status);

        boolean result = digitalTwinService.updateStatus(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId), Convert.toStr(status));

        log.info("Dolphin updateStatus digital twin finished, result = [{}] !", result);

        if (result){
            return Response.success("Dolphin updateStatus successful !");
        }else {
            return Response.failure("Dolphin updateStatus failed !");
        }
    }

    /****更新开始****/
    @RequestMapping("/preCreate")
    @ApiOperation("预创建孪生体")
    public Response<Boolean> preCreateDigitalTwin(@RequestBody List<Map<String, Object>> digitalTwinList) {
        log.info("PreCreateDigitalTwin digitalTwin info = {}", JSON.toJSON(digitalTwinList));

        boolean result = digitalTwinService.preCreateDigitalTwin(digitalTwinList);

        log.info("preCreateDigitalTwin twin finished ,result = {}!", result);

        if (result) {
            return Response.success("Pre create digital twin success !");
        } else {
            return Response.failure("Pre create digital twin error !");
        }
    }

    @RequestMapping("/active")
    @ApiOperation("将更新管理器中的孪生体替换到线上孪生体管理器中")
    public Response<Boolean> activeDigitalTwin(@RequestBody List<Map<String, Object>> digitalTwinList) {
        log.info("Active digitalTwin info = {}", JSON.toJSON(digitalTwinList));

        boolean result = digitalTwinService.activeDigitalTwin(digitalTwinList);

        log.info("Active digital twin finished ,result = {}!", result);

        if (result) {
            return Response.success();
        } else {
            return Response.failure();
        }
    }
    /****更新结束****/

    /**
     * 执行孪生体方法
     * @param requestParamDto
     * 入参：{"method":"kunlun/dt/api/entity/ck_0508_01/Services/add_service01","twinId":"2f180a0512ab4eee8791a7255ad9977d_12771259453344","params":"{\"abilityId\":\"12771259453344\",\"entityId\":\"g\",\"input\":\"hello\"}","port":7667,"requestType":"POST"}
     * @return
     */
    @RequestMapping("/executeTwinbody")
    @ApiOperation("执行孪生体方法")
    public Response<String> executeTwinbody(@RequestBody RequestParamDto requestParamDto) {
        log.info("executeTwinbody info = {}", JSON.toJSON(requestParamDto));

        return digitalTwinService.executeTwinbody(requestParamDto);

    }

}
