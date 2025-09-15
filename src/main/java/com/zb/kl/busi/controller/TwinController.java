package com.zb.kl.busi.controller;

import cn.hutool.core.convert.Convert;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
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
    private final DigitalTwinService digitalTwinService;
    private final IgniteCacheAble igniteCacheAble;

    @RequestMapping("/create")
    @Operation(summary = "创建孪生体", description = "创建孪生体")
    public Response<Void> createDigitalTwin(@RequestBody Map<String, Object> twinCodeMap) {
        String twinCode = Convert.toStr(twinCodeMap.get("twinCode"));
        try {
            log.info("Create digital twin [twinCode={}] start...", twinCode);

            digitalTwinService.createDigitalTwin(twinCode);

            log.info("Build digital twin [twinCode={}] completed.", twinCode);

            return Response.success();
        } catch (Exception e) {
            log.error("Create digital twin[twinCode={}] error!", twinCode, e);

            return Response.failure(String.format("Create digital twin[twinCode=%s] error! Failed reason is [%s]", twinCode, e.getMessage()));
        }
    }

    @Operation(summary = "销毁孪生体")
    @RequestMapping("/destroy")
    public Response<Void> destroyDigitalTwin(@RequestBody Map<String, Object> twinCodeMap) {
        String twinCode = Convert.toStr(twinCodeMap.get("twinCode"));
        try {
            log.info("Destroy digital twin [twinCode={}] start...", twinCode);

            digitalTwinService.destroyDigitalTwin(twinCode);

            log.info("Destroy digital twin [twinCode={}] completed.", twinCode);

            return Response.success();
        } catch (Exception e) {
            log.error("Destroy digital twin[twinCode={}] error!", twinCode, e);

            return Response.failure(String.format("Destroy digital twin[twinCode=%s] error! Failed reason is [%s]", twinCode, e.getMessage()));
        }
    }

    /****更新开始****/
    @RequestMapping("/preCreate")
    @Operation(summary = "预创建孪生体")
    public Response<Void> preCreateDigitalTwin(@RequestBody List<String> twinCodes) {
        try {
            log.info("Pre create digital twin [twinCodes={}] start...", twinCodes);

            digitalTwinService.preCreateDigitalTwin(twinCodes);

            log.info("Pre build digital twins [twinCodes={}] completed.", twinCodes);

            return Response.success();
        } catch (Exception e) {
            log.error("Prebuild digital twin error", e);

            return Response.failure(String.format("Prebuild digital twin failed. Failed reason is [%s]", e.getMessage()));
        }
    }

    @RequestMapping("/active")
    @Operation(summary = "将更新管理器中的孪生体替换到线上孪生体管理器中")
    public Response<Void> activeDigitalTwin(@RequestBody List<String> twinCodes) {
        try {
            log.info("Active digital twin [twinCodes={}] start...", twinCodes);

            digitalTwinService.activeDigitalTwin(twinCodes);

            log.info("Active digital twin [twinCodes={}] completed.", twinCodes);

            return Response.success();
        } catch (Exception e) {
            log.error("Active prebuild digital twin error", e);

            return Response.failure(String.format("Active digital twin failed, failed reason is [%s]", e.getMessage()));
        }
    }

    @RequestMapping("/rollback")
    @Operation(summary = "将更新管理器中的孪生体替换到线上孪生体管理器中")
    public Response<Void> rollbackDigitalTwin(@RequestBody List<String> twinCodes) {
        try {
            log.info("Rollback digital twin [twinCodes={}] start...", twinCodes);

            digitalTwinService.rollbackDigitalTwin(twinCodes);

            log.info("Rollback digital twin [twinCodes={}] completed.", twinCodes);

            return Response.success();
        } catch (Exception e) {
            log.error("Rollback prebuild digital twin error", e);

            return Response.failure(String.format("Rollback digital twin failed, failed reason is [%s]", e.getMessage()));
        }
    }
    /* ***更新结束****/

    @GetMapping("/isTwinExists")
    public Response<Void> isTwinExists(String twinCode) {
        String fullTwinDefinition = igniteCacheAble.getString(twinCode);
        if (null == fullTwinDefinition) {
            return Response.failure();
        }
        return Response.success();
    }
}
