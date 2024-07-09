package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.utils.response.Response;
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
    private static final String ABILITY_CODE = "abilityCode";

    private static final String TWIN_ID = "twinId";

    private static final String PROCESS_CODE = "processCode";

    private final DigitalTwinService digitalTwinService;

    private final ObjectMapper objectMapper;

    @RequestMapping("/create")
    @ApiOperation("创建孪生体")
    public Response<Object> createDigitalTwin(@RequestBody Map<String, Object> map) {
        try {
            log.info("Create digitalTwin info = {}", objectMapper.writeValueAsString(map));

            Object abilityCode = map.get(ABILITY_CODE);
            Object processCode = map.get(PROCESS_CODE);
            Object twinId = map.get(TWIN_ID);

            if (null == abilityCode || null == processCode || null == twinId) {
                log.error("Lack Necessary Params ! processCode = [{}], twinId = [{}], abilityCode = [{}]", processCode, twinId, abilityCode);

                return Response.failure(String.format("Lack Necessary Params ! processCode = [%s], twinId = [%s], abilityCode = [%s]", processCode, twinId, abilityCode));
            }

            Response<Object> result = digitalTwinService.createDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityCode));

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

            Object processCode = map.get(PROCESS_CODE);
            Object twinId = map.get(TWIN_ID);
            Object abilityCode = map.get(ABILITY_CODE);
            Object twinCode = map.get("twinCode");

            if (null == processCode || null == twinId || null == abilityCode || null == twinCode) {
                log.error("Lack Necessary Params ! processCode = [{}], twinId = [{}], abilityCode = [{}], twinCode = [{}]", processCode, twinId, abilityCode, twinCode);

                return Response.failure(String.format("Lack Necessary Params ! processCode = [%s], twinId = [%s], abilityCode = [%s], twinCode = [%s]", processCode, twinId, abilityCode, twinCode));
            }

            digitalTwinService.destroyDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityCode), Convert.toStr(twinCode));

            log.info("Destroy digital twin [{}] completed.", twinCode);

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
            Object processCode = map.get(PROCESS_CODE);
            Object twinId = map.get(TWIN_ID);
            Object abilityCode = map.get(ABILITY_CODE);
            Object status = map.get("status");
            Object twinCode = map.get("twinCode");

            log.info("UpdateStatus digital twin info [{}]", objectMapper.writeValueAsString(map));

            if (null == processCode || null == twinId || null == abilityCode || null == status || null == twinCode) {
                log.error("Lack necessary params processCode = {}, twinId = {}, abilityCode = {}, status = {}, twinCode = {}!", processCode, twinId, abilityCode, status, twinCode);

                return Response.failure(String.format("Lack necessary params processCode = [%s], twinCode = [%s], abilityCode = [%s], status = [%s], twinCode = [%s]!", processCode, twinCode, abilityCode, status, twinCode));
            }

            digitalTwinService.updateStatus(Convert.toStr(processCode), Convert.toStr(twinId), Convert.toStr(abilityCode), Convert.toStr(status), Convert.toStr(twinCode));

            log.info("UpdateStatus digital twin [{}] completed.", twinCode);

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
