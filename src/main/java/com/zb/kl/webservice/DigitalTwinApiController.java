package com.zb.kl.webservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * @date 2024/1/26 17:03
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体API服务
 **/

@Api(tags = "孪生体服务、资源服务、数据源执行控制器")
@Slf4j
@RestController
@RequiredArgsConstructor
public class DigitalTwinApiController {
    private final DigitalTwinApiService digitalTwinApiService;

    private final ObjectMapper objectMapper;

    /**
     * 执行孪生体实体服务接口
     * <p>
     * path: /digitalTinCode/serviceCode
     * <p>
     * {
     *     "entityCode": "demo_twin202405101016",
     *     "abilityCode" : "12771259453344"
     * }
     *
     * @param params
     * @param twinCode
     * @param serviceCode
     * @return
     */
    @ApiOperation(value = "孪生体服务接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "twinCode", value = "孪生体编码", paramType = "path"),
            @ApiImplicitParam(name = "serviceCode", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
            @ApiImplicitParam(name = "debug", value = "是否调试模式", paramType = "header"),
    })
    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceCode}")
    public Object invokeDigitalTwinService(@RequestBody Map<String, Object> params,
                                           @PathVariable("DigitalTwin") String twinCode,
                                           @PathVariable("ServiceCode") String serviceCode,
                                           @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                           @RequestHeader(name = "debug", required = false) String debug,
                                           HttpServletResponse response) {
        log.info("DigitalTwin [{}] serviceCode [{}] traceId[{}] invoke start", twinCode, serviceCode, traceId);

        try {
            Object result = digitalTwinApiService.invokeDigitalTwinService(params, twinCode, serviceCode, response);
            log.info("DigitalTwinApiController invokeDigitalTwinService completed! result = [{}]", objectMapper.writeValueAsString(result));

            // 若是调试模式，将traceId返回
            Map<String, Object> resultMap = getResultMap(debug, result);
            if (resultMap != null) return resultMap;

            return result;
        } catch (Exception e) {
            log.error("DigitalTwin [{}] serviceCode [{}] invoke Failed.", twinCode, serviceCode, e);
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("DigitalTwin [%s] serviceCode [%s] invoke Failed. Failed reason is [%s]", twinCode, serviceCode, e.getMessage()))).toMap();
        }
    }

    @ApiOperation(value = "模型普通服务接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "abilitycode", value = "能力中心编码", paramType = "path"),
            @ApiImplicitParam(name = "twincode", value = "孪生体编码", paramType = "path"),
            @ApiImplicitParam(name = "entitycode", value = "实体编码", paramType = "path"),
            @ApiImplicitParam(name = "propcode", value = "孪生体属性编码", paramType = "path"),
            @ApiImplicitParam(name = "function", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
            @ApiImplicitParam(name = "debug", value = "是否调试模式", paramType = "header"),
    })
    @PostMapping(value = "/{abilitycode}/twin/{twincode}/entity/{entitycode}/prop/{propcode}/function/{function}")
    public Object invokeModelCommonService(@RequestBody Map<String, Object> params,
                                           @PathVariable("abilitycode") String abilityCode,
                                           @PathVariable("twincode") String twinCode,
                                           @PathVariable("entitycode") String entityCode,
                                           @PathVariable("propcode") String propCode,
                                           @PathVariable("function") String function,
                                           @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                           @RequestHeader(name = "debug", required = false) String debug,
                                           HttpServletResponse response) {
        log.info("能力中心[编码={}] 孪生体[编码={}] 实体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 普通服务执行开始...", abilityCode, twinCode, entityCode, propCode, function, traceId);

        try {
            Object result = digitalTwinApiService.invokeAspectModelService(params, abilityCode, twinCode, entityCode, propCode, function, response);
            log.info("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 普通服务执行完成,[结果={}]", twinCode, propCode, function, traceId, objectMapper.writeValueAsString(result));

            Map<String, Object> resultMap = getResultMap(debug, result);
            if (resultMap != null) return resultMap;

            return result;
        } catch (Exception e) {
            log.error("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 普通服务执行失败", twinCode, propCode, function, e);
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("孪生体[编码=%s] 属性[编码=%s] 服务[编码=%s] [追踪id=%s] 普通服务执行失败，[失败原因=%s]",
                    twinCode, propCode, function, traceId, e.getMessage()))).toMap();
        }
    }

    @ApiOperation(value = "模型流式服务接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "abilitycode", value = "能力中心编码", paramType = "path"),
            @ApiImplicitParam(name = "twincode", value = "孪生体编码", paramType = "path"),
            @ApiImplicitParam(name = "entitycode", value = "实体编码", paramType = "path"),
            @ApiImplicitParam(name = "propcode", value = "孪生体属性编码", paramType = "path"),
            @ApiImplicitParam(name = "function", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
            @ApiImplicitParam(name = "debug", value = "是否调试模式", paramType = "header"),
    })
    @PostMapping(value = "/stream/{abilitycode}/twin/{twincode}/entity/{entitycode}/prop/{propcode}/function/{function}",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Object invokeModelStreamService(@RequestBody Map<String, Object> params,
                                           @PathVariable("abilitycode") String abilityCode,
                                           @PathVariable("twincode") String twinCode,
                                           @PathVariable("entitycode") String entityCode,
                                           @PathVariable("propcode") String propCode,
                                           @PathVariable("function") String function,
                                           @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                           @RequestHeader(name = "debug", required = false) String debug,
                                           HttpServletResponse response) {
        log.info("能力中心[编码={}] 孪生体[编码={}] 实体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 流式服务执行开始...", abilityCode, twinCode, entityCode, propCode, function, traceId);

        try {
            Object result = digitalTwinApiService.invokeAspectModelService(params, abilityCode, twinCode, entityCode, propCode, function, response);
            log.info("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 流式服务执行完成,[结果={}]", twinCode, propCode, function, traceId, objectMapper.writeValueAsString(result));

            Map<String, Object> resultMap = getResultMap(debug, result);
            if (resultMap != null) return resultMap;

            return result;
        } catch (Exception e) {
            log.error("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 流式服务执行失败", twinCode, propCode, function, e);
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("孪生体[编码=%s] 属性[编码=%s] 服务[编码=%s] [追踪id=%s] 流式服务执行失败，[失败原因=%s]",
                    twinCode, propCode, function, traceId, e.getMessage()))).toMap();
        }
    }

    @Nullable
    private static Map<String, Object> getResultMap(String debug, Object result) {
        // 若是调试模式，将traceId返回
        if (null != debug && !debug.isEmpty()) {
            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("result", result);
            resultMap.put("traceId", MDC.get("traceId"));
            MDC.clear();
            return resultMap;
        }

        MDC.clear();
        return null;
    }

    /**
     * 执行资源服务接口
     * <p>
     * path: /ResourceName/serviceCode
     * <p>
     * {}
     *
     * @param params
     * @param resourceName
     * @param serviceCode
     * @return
     */
    @ApiOperation(value = "资源服务接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "Resource", value = "资源名称", paramType = "path"),
            @ApiImplicitParam(name = "serviceCode", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
    })
    @PostMapping("/dt/api/resource/{Resource}/Services/{serviceCode}")
    public Object invokeResourceService(@RequestBody Map<String, Object> params,
                                        @PathVariable("Resource") String resourceName,
                                        @PathVariable("serviceCode") String serviceCode,
                                        @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId) {
        try {
            log.info("Resources [{}] serviceCode [{}] traceId [{}] invoke start", resourceName, serviceCode, traceId);

            Object result = digitalTwinApiService.invokeResourceService(params, resourceName, serviceCode);

            log.info("DigitalTwinApiController invokeResourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));
            MDC.clear();

            return result;
        } catch (JsonProcessingException e) {
            log.error("Resources [{}] serviceCode [{}] invoke Failed. Failed reason is [{}]", resourceName, serviceCode, e.getMessage());
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute ResourceName [%s] serviceCode [%s] Error. Error reason is [%s]", resourceName, serviceCode, e.getMessage()))).toMap();
        }
    }

    /**
     * 执行数据源服务接口
     *
     * @param params
     * @param datasourceInstanceId 数据源实例id
     * @param serviceCode
     * @return
     */
    @ApiOperation(value = "数据源服务接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "DataSourceInstanceId", value = "数据源实例id", paramType = "path"),
            @ApiImplicitParam(name = "serviceCode", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
    })
    @PostMapping("/dt/api/datasource/{DataSourceInstanceId}/Services/{serviceCode}")
    public Object invokeDataSourceService(@RequestBody Map<String, Object> params,
                                          @PathVariable("DataSourceInstanceId") String datasourceInstanceId,
                                          @PathVariable("serviceCode") String serviceCode,
                                          @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId) {
        try {
            log.info("DataSourceInstanceId [{}] serviceCode [{}] traceId [{}] invoke start", datasourceInstanceId, serviceCode, traceId);

            Object result = digitalTwinApiService.invokeDatasourceService(params, datasourceInstanceId, serviceCode);

            log.info("DigitalTwinApiController invokeDatasourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));
            MDC.clear();

            return result;
        } catch (JsonProcessingException e) {
            log.error("DataSourceInstanceId [{}] serviceCode [{}] invoke Failed. Failed reason is [{}]", datasourceInstanceId, serviceCode, e.getMessage());
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute DataSourceInstanceId [%s] serviceCode [%s] Error. Error reason is [%s]", datasourceInstanceId, serviceCode, e.getMessage()))).toMap();
        }
    }
}
