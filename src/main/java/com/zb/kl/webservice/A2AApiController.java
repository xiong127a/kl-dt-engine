package com.zb.kl.webservice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.a2a.domain.message.JsonRpcRequest;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.A2AApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * A2A服务对外接口
 */
@Tag(name = "A2A服务对外接口")
@Slf4j
@RestController()
@RequestMapping("/a2a")
@RequiredArgsConstructor
public class A2AApiController {
    private final A2AApiService a2AApiService;
    private static final ObjectMapper objectMapper = new ObjectMapper().disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);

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
     * @param entitycode
     * @return
     */
    @Operation(summary = "孪生体服务A2A接口", description = "孪生体服务A2A接口",
        parameters = {
            @Parameter(name = "params", description = "服务执行参数", required = true),
            @Parameter(name = "abilitycode", description = "能力中心编码"),
            @Parameter(name = "entitycode", description = "实体编码"),
            @Parameter(name = "userid", description = "用户id"),
            @Parameter(name = "traceId", description = "追踪id"),
            @Parameter(name = "Debug", description = "是否调试模式"),
            @Parameter(name = "Accept", description = "接收消息头类型", example = "text/event-stream"),
    })
    @PostMapping("/api/{abilitycode}/entity/{entitycode}/userid/{userid}")
    public Object invokeTask(@RequestBody JsonRpcRequest<?> jsonRpcRequest,
                                     @PathVariable("abilitycode") String abilityCode,
                                     @PathVariable("entitycode") String entitycode,
                                     @PathVariable("userid") String userid,
                                     @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                                     @RequestHeader(name = "Debug", required = false) String debug) {
        log.info("abilityCode [{}] entitycode [{}] traceId[{}] invoke start", abilityCode, traceId, userid);

        try {
            Object result = a2AApiService.invokeTask(jsonRpcRequest, abilityCode, entitycode, userid);
            return result;
//            log.info("DigitalTwinApiController invokeTask completed! result = [{}]", objectMapper.writeValueAsString(result));
//
//            // 若是调试模式，将traceId返回
//            return addTraceId(debug, result);
        } catch (Exception e) {
            log.info("abilityCode [{}] entitycode [{}] traceId[{}] invoke Failed", abilityCode, traceId, e);
            Map<String, Object> map = ResponseToJsonUtil.toJSON(Response.failure(String.format("abilityCode [%s] entitycode [%s] invoke Failed. Failed reason is [%s]", abilityCode, entitycode, e.getMessage()))).toMap();
            return addTraceId(debug, map);
        }
    }


    private static Object addTraceId(String debug, Object result) {
        // 若是调试模式，将traceId返回
        if (null != debug && !debug.isEmpty()) {
            Map<String, Object> resultMap = objectMapper.convertValue(result, new TypeReference<>() {
            });
            resultMap.put("traceId", MDC.get("traceId"));
            MDC.clear();
            return resultMap;
        }

        MDC.clear();
        return result;
    }

}
