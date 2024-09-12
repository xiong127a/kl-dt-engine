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
public class TwinController {
    private static final String ABILITY_CODE = "abilityCode";

    private static final String TWIN_ID = "twinId";

    private static final String PROCESS_CODE = "processCode";

    private final DigitalTwinService digitalTwinService;

    private final ObjectMapper objectMapper;

    @RequestMapping("/create")
    @ApiOperation("创建孪生体")
    public Response<Object> createDigitalTwin(@RequestBody Map<String, Object> twinCodeMap) {
        try {
            String twinCode = Convert.toStr(twinCodeMap.get("twinCode"));

            log.info("Create digitalTwin [twinCode={}]", twinCode);

            Response<Object> result = digitalTwinService.createDigitalTwin(twinCode);

            log.info("Create digital twin completed");

            return result;
        } catch (Exception e) {
            log.error("Create digital twin error!", e);

            return Response.failure(String.format("Create digital twin error! Failed reason is [%s]", e.getMessage()));
        }
    }

    @ApiOperation("销毁孪生体")
    @RequestMapping("/destroyDigitalTwin")
    public Response<Boolean> destroyDigitalTwin(@RequestBody Map<String, Object> twinCodeMap) {
        try {
            String twinCode = Convert.toStr(twinCodeMap.get("twinCode"));

            log.info("Destroy twin code [{}] start...", twinCode);

            digitalTwinService.destroyDigitalTwin(twinCode);

            log.info("Destroy twin code [{}] completed.", twinCode);

            return Response.success();
        } catch (Exception e) {
            log.error("Destroy digital twin error!", e);

            return Response.failure(String.format("Destroy digital twin error! Failed reason is [%s]", e.getMessage()));
        }

    }

    /****更新开始****/
    @RequestMapping("/preCreate")
    @ApiOperation("预创建孪生体")
    public Response<String> preCreateDigitalTwin(@RequestBody List<String> twinCodes) {
        try {
            log.info("Pre create digital twin [twinCodes={}] start...", twinCodes);

            digitalTwinService.preCreateDigitalTwin(twinCodes);

            log.info("Prebuild digital twin completed.");

            return Response.success("Prebuild digital twin completed.");
        } catch (Exception e) {
            log.error("Prebuild digital twin error", e);

            return Response.failure(String.format("Prebuild digital twin failed. Failed reason is [%s]", e.getMessage()));
        }
    }

    @RequestMapping("/active")
    @ApiOperation("将更新管理器中的孪生体替换到线上孪生体管理器中")
    public Response<Boolean> activeDigitalTwin(@RequestBody List<String> twinCodes) {
        try {
            log.info("Active digital twin [twinCodes={}] start...", twinCodes);

            digitalTwinService.activeDigitalTwin(twinCodes);

            log.info("Active digital twin completed.");

            return Response.success("Active digital twin completed.");
        } catch (Exception e) {
            log.error("Active prebuild digital twin error", e);

            return Response.failure(String.format("Active digital twin failed, failed reason is [%s]", e.getMessage()));
        }
    }
    /****更新结束****/
}
