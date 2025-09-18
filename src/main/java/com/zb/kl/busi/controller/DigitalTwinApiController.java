package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zb.kl.busi.service.DigitalTwinApiService;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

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
    static ObjectMapper objectMapper;

    static {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 文件上传
     *
     * @param params
     * @param twinCode
     * @return
     */
    @Operation(summary = "文件上传", description = "文件上传",
            parameters = {
                    @Parameter(name = "file", description = "上传的文档", required = false),
                    @Parameter(name = "params", description = "服务执行参数，需要abilityCode，可能需要entityCode", required = false),
                    @Parameter(name = "twinCode", description = "孪生体编码", required = true),
//                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式")
            })
//    @PostMapping("/dt/api/stream/twin/{twinCode}/entity/{entityCode}/service/{serviceCode}")
    @PostMapping(value = "/dt/api/twin/{twinCode}/stream/put", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    public Object invokeDigitalTwinStreamService(@RequestPart(value = "file", required = false)MultipartFile file,
                                                 @RequestPart(value = "params", required = false) Map<String, Object> params,
                                                 @PathVariable("twinCode") String twinCode,
//                                                 @PathVariable("serviceCode") String serviceCode,
                                                 @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                                 @RequestHeader(name = HttpUtilities.DEBUG_HEADER, required = false) String debug,
                                                 HttpServletResponse response) {
        try {
            log.info("DigitalTwin [{}] traceId[{}] params[{}] invoke start",
                    twinCode, traceId, objectMapper.writeValueAsString(params));

            Object result = digitalTwinApiService.invokeDigitalTwinStreamService(file, twinCode, params);
            log.info("DigitalTwinApiController invokeDigitalTwinStreamService completed! result = [{}]", objectMapper.writeValueAsString(result));

            // 若是调试模式，将traceId返回
            return addTraceId(debug, result);
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]文档上传 追踪[traceId={}]服务失败。", twinCode, traceId, e);

            Response<Object> failure = Response.failure(String.format("孪生体[%s]执行文档上传服务失败，具体原因请查看后台日志。", twinCode));
            return addTraceId(debug, failure);
        } finally {
            MDC.clear();
        }
    }

    @Operation(summary = "文件预览", description = "文件预览",
            parameters = {
                    @Parameter(name = "twinCode", description = "孪生体编码", required = true),
                    @Parameter(name = "filename", description = "文件名", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式")
            })
    @PostMapping("/dt/api/twin/{twinCode}/stream/previewFile")
    public Object previewFile(@PathVariable("twinCode") String twinCode,
                             @RequestParam("filename") String filename,
                             @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                             @RequestHeader(name = HttpUtilities.DEBUG_HEADER, required = false) String debug) {
        log.info("DigitalTwin [{}] traceId[{}] filename[{}] invoke start", twinCode, traceId, filename);
        try {

            ResponseEntity<ByteArrayResource> response = this.digitalTwinApiService.previewFile(filename);

            return addTraceId(debug, response);
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]文档预览 追踪[traceId={}]服务失败。", twinCode, traceId, e);

            Response<Object> failure = Response.failure(String.format("孪生体[%s]执行文档预览失败，具体原因请查看后台日志。", twinCode));
            return addTraceId(debug, failure);
        } finally {
            MDC.clear();
        }
    }

    @Operation(summary = "移除文件", description = "移除文件",
            parameters = {
                    @Parameter(name = "twinCode", description = "孪生体编码", required = true),
                    @Parameter(name = "filenames", description = "文件名", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式")
            })
    @PostMapping("/dt/api/twin/{twinCode}/stream/removeFiles")
    public Object previewFile(@PathVariable("twinCode") String twinCode,
                              @RequestParam("filenames") Set<String> filenames,
                              @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                              @RequestHeader(name = HttpUtilities.DEBUG_HEADER, required = false) String debug) {
        log.info("DigitalTwin [{}] traceId[{}] filenames[{}] invoke start", twinCode, traceId, filenames);
        try {

            this.digitalTwinApiService.removeFiles(filenames);

            return addTraceId(debug, null);
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]移除文件 追踪[traceId={}]服务失败。", twinCode, traceId, e);

            Response<Object> failure = Response.failure(String.format("孪生体[%s]执行移除文件失败，具体原因请查看后台日志。", twinCode));
            return addTraceId(debug, failure);
        } finally {
            MDC.clear();
        }
    }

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
                    @Parameter(name = "params", description = "服务执行参数，需要abilityCode，可能需要entityCode", required = true),
                    @Parameter(name = "twinCode", description = "孪生体编码", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id"),
                    @Parameter(name = "Debug", description = "是否调试模式"),
                    @Parameter(name = "Accept", description = "接收消息头类型", example = "text/event-stream"),
                    @Parameter(name = "Format", description = "是否格式化结果", example = "true")
            })
    @PostMapping("/dt/api/entity/{twinCode}/Services/{serviceCode}")
    public Object invokeDigitalTwinService(@RequestBody Map<String, Object> params,
                                           @PathVariable("twinCode") String twinCode,
                                           @PathVariable("serviceCode") String serviceCode,
                                           @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                           @RequestHeader(name = HttpUtilities.DEBUG_HEADER, required = false) String debug,
                                           @RequestHeader(name = HttpUtilities.ACCEPT_HEADER, required = false) String accept,
                                           @RequestHeader(name = HttpUtilities.FORMAT_HEADER, required = false) String format,
                                           HttpServletResponse response) {
        try {
            log.info("DigitalTwin [{}] serviceCode [{}] traceId[{}] accept[{}] format[{}] params[{}] invoke start",
                    twinCode, serviceCode, traceId, accept, format, objectMapper.writeValueAsString(params));

            Object result = digitalTwinApiService.invokeDigitalTwinService(params, twinCode, serviceCode, accept, response, format);
            log.info("DigitalTwinApiController invokeDigitalTwinService completed! result = [{}]", objectMapper.writeValueAsString(result));

            // 若是调试模式，将traceId返回
            return addTraceId(debug, result);
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]中[serviceCode={}]追踪[traceId={}]服务失败。", twinCode, serviceCode, traceId, e);

            Response<Object> failure = Response.failure(String.format("孪生体[%s]执行[%s]服务失败，具体原因请查看后台日志。", twinCode, serviceCode));
            return addTraceId(debug, failure);
        } finally {
            MDC.clear();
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
                    @Parameter(name = "X-Trace-Id", description = "追踪id"),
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
                                     @RequestHeader(name = HttpUtilities.DEBUG_HEADER, required = false) String debug) {
        log.info("能力中心[编码={}] 孪生体[编码={}] 实体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 模型服务执行开始...", abilityCode, twinCode, entityCode, propCode, function, traceId);

        try {
            Object result = digitalTwinApiService.invokeModelService(params, abilityCode, twinCode, entityCode, propCode, function);
            log.info("孪生体[编码={}] 属性[编码={}] 服务[编码={}] [追踪id={}] 模型服务执行完成,[结果={}]", twinCode, propCode, function, traceId, objectMapper.writeValueAsString(result));

            return addTraceId(debug, result);
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]上属性[propCode={}]的[serviceCode={}]服务时失败", twinCode, propCode, function, e);

            Response<Object> failure = Response.failure(String.format("孪生体[%s]属性[%s]执行[%s]服务失败,具体原因请查看后台日志。",
                    twinCode, propCode, function));
            return addTraceId(debug, failure);
        } finally {
            MDC.clear();
        }
    }

    private static Object addTraceId(String debug, Object result) {
        // 若是调试模式，将traceId返回
        if (null != debug && !debug.isEmpty()) {
            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("result", result);
            resultMap.put("traceId", MDC.get("traceId"));
            return resultMap;
        }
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
                    @Parameter(name = "resourceName", description = "资源名称", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id")
            })
    @PostMapping("/dt/api/resource/{resourceName}/Services/{serviceCode}")
    public Object invokeResourceService(@RequestBody Map<String, Object> params,
                                        @PathVariable("resourceName") String resourceName,
                                        @PathVariable("serviceCode") String serviceCode,
                                        @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId) {
        try {
            log.info("Resources [{}] serviceCode [{}] traceId [{}] invoke start", resourceName, serviceCode, traceId);

            Object result = digitalTwinApiService.invokeResourceService(params, resourceName, serviceCode);

            log.info("DigitalTwinApiController invokeResourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));

            return result;
        } catch (JsonProcessingException e) {
            log.error("执行[resourceName={}]资源[serviceCode={}]服务失败。", resourceName, serviceCode, e);

            return Response.failure(String.format("执行[reasonName=%s]资源[serviceCode=%s]服务时失败，失败原因为[reason=%s]。", resourceName, serviceCode, e.getMessage()));
        } finally {
            MDC.clear();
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
                    @Parameter(name = "datasourceInstanceId", description = "数据源实例id", required = true),
                    @Parameter(name = "serviceCode", description = "服务编码", required = true),
                    @Parameter(name = "X-Trace-Id", description = "追踪id")
            })
    @PostMapping("/dt/api/datasource/{datasourceInstanceId}/Services/{serviceCode}")
    public Object invokeDataSourceService(@RequestBody Map<String, Object> params,
                                          @PathVariable("datasourceInstanceId") String datasourceInstanceId,
                                          @PathVariable("serviceCode") String serviceCode,
                                          @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId) {
        try {
            log.info("DataSourceInstanceId [{}] serviceCode [{}] traceId [{}] invoke start", datasourceInstanceId, serviceCode, traceId);

            Object result = digitalTwinApiService.invokeDatasourceService(params, datasourceInstanceId, serviceCode);

            log.info("DigitalTwinApiController invokeDatasourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));

            return result;
        } catch (JsonProcessingException e) {
            log.error("执行[datasourceInstanceId={}]数据源[serviceCode={}]服务失败", datasourceInstanceId, serviceCode, e);

            return Response.failure(String.format("执行[datasourceInstanceId=%s]数据源[serviceCode=%s]服务失败，失败原因为[reason=%s]",
                    datasourceInstanceId, serviceCode, e.getMessage()));
        } finally {
            MDC.clear();
        }
    }
}
