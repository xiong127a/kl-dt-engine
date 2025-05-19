package com.zb.kl.webservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * @date 2024/1/26 17:03
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体API服务
 **/

@Tag(name = "孪生体服务、资源服务、数据源执行控制器")
@Slf4j
@RestController
@RequiredArgsConstructor
public class DigitalTwinApiController {
    private final DigitalTwinApiService digitalTwinApiService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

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
    @Operation(summary = "孪生体服务接口", description = "执行孪生体实体服务接口",
            parameters = {
                    @Parameter(name = "params", description = "服务执行参数", required = true),
                    @Parameter(name = "twinCode", description = "孪生体编码", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "traceId", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式"),
                    @Parameter(name = "Accept", description = "接收消息头类型", example = "text/event-stream")
            })
    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceCode}")
    public Object invokeDigitalTwinService(@RequestBody Map<String, Object> params,
                                           @PathVariable("DigitalTwin") String twinCode,
                                           @PathVariable("ServiceCode") String serviceCode,
                                           @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                           @RequestHeader(name = "Debug", required = false) String debug,
                                           @RequestHeader(name = "Accept", required = false) String accept,
                                           HttpServletResponse response) {
        log.info("DigitalTwin [{}] serviceCode [{}] traceId[{}] accept[{}] invoke start", twinCode, serviceCode, traceId, accept);

        try {
            Object result = digitalTwinApiService.invokeDigitalTwinService(params, twinCode, serviceCode, accept, response);
            log.info("DigitalTwinApiController invokeDigitalTwinService completed! result = [{}]", objectMapper.writeValueAsString(result));

            // 若是调试模式，将traceId返回
            return addTraceId(debug, result);
        } catch (Exception e) {
            log.error("DigitalTwin [{}] serviceCode [{}] invoke Failed.", twinCode, serviceCode, e);

            Map<String, Object> map = ResponseToJsonUtil.toJSON(Response.failure(String.format("DigitalTwin [%s] serviceCode [%s] invoke Failed. Failed reason is [%s]", twinCode, serviceCode, e.getMessage()))).toMap();
            return addTraceId(debug, map);
        }
    }

    @Operation(summary = "模型服务接口", description = "执行模型服务接口",
            parameters = {
                    @Parameter(name = "params", description = "服务执行参数", required = true),
                    @Parameter(name = "abilitycode", description = "能力中心编码", required = true),
                    @Parameter(name = "twincode", description = "孪生体编码", required = true),
                    @Parameter(name = "entitycode", description = "实体编码", required = true),
                    @Parameter(name = "propcode", description = "孪生体属性编码", required = true),
                    @Parameter(name = "function", description = "服务编码", required = true),
                    @Parameter(name = "traceId", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式"),
                    @Parameter(name = "Accept", description = "请求头", example = "text/event-stream")
            })
    @PostMapping(value = "/{abilitycode}/twin/{twincode}/entity/{entitycode}/prop/{propcode}/function/{function}")
    public Object invokeModelService(@RequestBody Map<String, Object> params,
                                     @PathVariable("abilitycode") String abilityCode,
                                     @PathVariable("twincode") String twinCode,
                                     @PathVariable("entitycode") String entityCode,
                                     @PathVariable("propcode") String propCode,
                                     @PathVariable("function") String function,
                                     @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                     @RequestHeader(name = "Debug", required = false) String debug) {
        log.info("能力中心[编码={}] 孪生体[编码={}] 实体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 模型服务执行开始...", abilityCode, twinCode, entityCode, propCode, function, traceId);

        try {
            Object result = digitalTwinApiService.invokeModelService(params, abilityCode, twinCode, entityCode, propCode, function);
            log.info("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 模型服务执行完成,[结果={}]", twinCode, propCode, function, traceId, objectMapper.writeValueAsString(result));

            return addTraceId(debug, result);
        } catch (Exception e) {
            log.error("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 模型服务执行失败", twinCode, propCode, function, e);

            Map<String, Object> map = ResponseToJsonUtil.toJSON(Response.failure(String.format("孪生体[编码=%s] 属性[编码=%s] 服务[编码=%s] [追踪id=%s] 模型服务执行失败，[失败原因=%s]",
                    twinCode, propCode, function, traceId, e.getMessage()))).toMap();
            return addTraceId(debug, map);
        }
    }

    private static Object addTraceId(String debug, Object result) {
        // 若是调试模式，将traceId返回
        if (null != debug && !debug.isEmpty()) {
            Map<String, Object> resultMap = objectMapper.convertValue(result, new TypeReference<>() {});
            resultMap.put("traceId", MDC.get("traceId"));
            MDC.clear();
            return resultMap;
        }

        MDC.clear();
        return result;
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
    @Operation(summary = "资源服务接口", description = "执行资源服务接口",
            parameters = {
                    @Parameter(name = "params", description = "服务执行参数", required = true),
                    @Parameter(name = "Resource", description = "资源名称", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "traceId", description = "追踪id")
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
    @Operation(summary = "数据源服务接口", description = "执行数据源服务接口",
            parameters = {
                    @Parameter(name = "params", description = "服务执行参数", required = true),
                    @Parameter(name = "DataSourceInstanceId", description = "数据源实例id", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "traceId", description = "追踪id")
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
