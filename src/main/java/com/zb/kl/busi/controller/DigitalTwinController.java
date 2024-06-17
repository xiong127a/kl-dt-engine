package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Response;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final ObjectMapper objectMapper;

    @RequestMapping("/create")
    @ApiOperation("创建孪生体")
    public Response<Object> createDigitalTwin(@RequestBody Map<String, Object> map) {
        try {
            log.info("Create digitalTwin info = {}", objectMapper.writeValueAsString(map));

            Object abilityId = map.get("abilityId");
            Object processCode = map.get("processCode");
            Object twinId = map.get("twinId");

            if (null == abilityId || null == processCode || null == twinId) {
                log.error("Lack Necessary Params ! processCode = [{}], twinId = [{}], abilityId = [{}]", processCode, twinId, abilityId);

                return Response.failure(String.format("Lack Necessary Params ! processCode = [%s], twinId = [%s], abilityId = [%s]", processCode, twinId, abilityId));
            }

            Response<Object> result = digitalTwinService.createDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId));

            log.info("Create digital twin completed");

            return result;
        } catch (Exception e) {
            log.error("Create digital twin error!", e);

            return Response.failure(String.format("Create digital twin error! Failed reason is [%s]", e.getMessage()));
        }
    }

    @ApiOperation("销毁孪生体")
    @RequestMapping("/destroyDigitalTwin")
    public Response<Boolean> destroyDigitalTwin(@RequestBody Map<String, Object> map) {
        try {
            log.info("Destroy digitalTwin info = {}", objectMapper.writeValueAsString(map));

            Object processCode = map.get("processCode");
            Object twinId = map.get("twinId");
            Object abilityId = map.get("abilityId");
            Object twinName = map.get("twinName");

            if (null == processCode || null == twinId || null == abilityId || null == twinName) {
                log.error("Lack Necessary Params ! processCode = [{}], twinId = [{}], abilityId = [{}], twinName = [{}]", processCode, twinId, abilityId, twinName);

                return Response.failure(String.format("Lack Necessary Params ! processCode = [%s], twinId = [%s], abilityId = [%s], twinName = [%s]", processCode, twinId, abilityId, twinName));
            }

            digitalTwinService.destroyDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId), Convert.toStr(twinName));

            log.info("Destroy digital twin [{}] completed.", twinName);

            return Response.success();
        } catch (Exception e) {
            log.error("Destroy digital twin error!", e);

            return Response.failure(String.format("Destroy digital twin error! Failed reason is [%s]", e.getMessage()));
        }

    }

    @RequestMapping("/updateStatus")
    @ApiOperation("更新孪生体状态")
    public Response<Boolean> updateStatus(@RequestBody Map<String, Object> map) {
        try {
            Object processCode = map.get("processCode");
            Object twinId = map.get("twinId");
            Object abilityId = map.get("abilityId");
            Object status = map.get("status");
            Object twinName = map.get("twinName");

            log.info("UpdateStatus digital twin info [{}]", objectMapper.writeValueAsString(map));

            if (null == processCode || null == twinId || null == abilityId || null == status || null == twinName) {
                log.error("Lack necessary params processCode = {}, twinId = {}, abilityId = {}, status = {}, twinName = {}!", processCode, twinId, abilityId, status, twinName);

                return Response.failure(String.format("Lack necessary params processCode = [%s], twinId = [%s], abilityId = [%s], status = [%s], twinName = [%s]!", processCode, twinId, abilityId, status, twinName));
            }

            digitalTwinService.updateStatus(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityId), Convert.toStr(status), Convert.toStr(twinName));

            log.info("UpdateStatus digital twin [{}] completed.", twinName);

            return Response.success("Dolphin updateStatus successful !");
        } catch (Exception e) {
            log.error("Dolphin updateStatus failed !", e);

            return Response.failure(String.format("Dolphin updateStatus failed ! Failed reason is [%s]", e.getMessage()));
        }


    }

    /****更新开始****/
    @RequestMapping("/preCreate")
    @ApiOperation("预创建孪生体")
    public Response<String> preCreateDigitalTwin(@RequestBody List<Map<String, Object>> digitalTwinList) {
        try {
            log.info("PreCreateDigitalTwin digitalTwin info = {}", objectMapper.writeValueAsString(digitalTwinList));

            digitalTwinService.preCreateDigitalTwin(digitalTwinList);

            log.info("Prebuild digital twin completed");

            return Response.success("Prebuild digital twin successful.");
        } catch (Exception e) {
            log.error("Prebuild digital twin error", e);

            return Response.failure(String.format("Prebuild digital twin failed, failed reason is [%s]", e.getMessage()));
        }
    }

    @RequestMapping("/active")
    @ApiOperation("将更新管理器中的孪生体替换到线上孪生体管理器中")
    public Response<Boolean> activeDigitalTwin(@RequestBody List<Map<String, Object>> digitalTwinList) {
        try {
            log.info("Active digitalTwin info = {}", objectMapper.writeValueAsString(digitalTwinList));

            digitalTwinService.activeDigitalTwin(digitalTwinList);

            log.info("Active digital twin completed");

            return Response.success("Active digital twin successful");
        } catch (Exception e) {
            log.error("Active prebuild digital twin error!", e);

            return Response.failure(String.format("Active digital twin failed, failed reason is [%s]", e.getMessage()));
        }
    }
    /****更新结束****/
}
