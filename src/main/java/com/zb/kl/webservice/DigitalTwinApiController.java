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
import org.slf4j.MDC;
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
            if (null != debug && !debug.isEmpty()) {
                Map<String, Object> resultMap = new HashMap<>();
                resultMap.put("result", result);
                resultMap.put("traceId", MDC.get("traceId"));
                MDC.clear();
                return resultMap;
            }

            MDC.clear();

            return result;
        } catch (Exception e) {
            log.error("DigitalTwin [{}] serviceCode [{}] invoke Failed.", twinCode, serviceCode, e);
            MDC.clear();

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("DigitalTwin [%s] serviceCode [%s] invoke Failed. Failed reason is [%s]", twinCode, serviceCode, e.getMessage()))).toMap();
        }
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
