package com.zb.kl.webservice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.a2a.domain.message.SendTaskRequest;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.A2AApiService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * A2A服务对外接口
 */
@Api(tags = "A2A服务对外接口")
@Slf4j
@RestController()
@RequestMapping("/a2a")
@RequiredArgsConstructor
public class A2AApiController {
    private final A2AApiService a2AApiService;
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
     * @param sendTaskRequest
     * @param twincode
     * @param entitycode
     * @param servicecode
     * @return
     */
    @ApiOperation(value = "孪生体服务A2A接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "params", value = "服务执行参数", required = true, paramType = "body"),
            @ApiImplicitParam(name = "abilitycode", value = "能力中心编码", paramType = "path"),
            @ApiImplicitParam(name = "twincode", value = "孪生体编码", paramType = "path"),
            @ApiImplicitParam(name = "entitycode", value = "实体编码", paramType = "path"),
            @ApiImplicitParam(name = "servicecode", value = "服务编码", paramType = "path"),
            @ApiImplicitParam(name = "userid", value = "用户id", paramType = "path"),
            @ApiImplicitParam(name = "sessionid", value = "会话id", paramType = "path"),
            @ApiImplicitParam(name = "traceId", value = "追踪id", paramType = "header"),
            @ApiImplicitParam(name = "Debug", value = "是否调试模式", paramType = "header"),
            @ApiImplicitParam(name = "Accept", value = "接收消息头类型", paramType = "header", example = "text/event-stream"),
    })
    @PostMapping("/api/{abilitycode}/twin/{twincode}/entity/{entitycode}/servicecode/{servicecode}/userid/{userid}/sessionid/{sessionid}")
    public Object invokeTask(@RequestBody SendTaskRequest sendTaskRequest,
                             @PathVariable("abilitycode") String abilityCode,
                             @PathVariable("twincode") String twincode,
                             @PathVariable("entitycode") String entitycode,
                             @PathVariable("servicecode") String servicecode,
                             @PathVariable("userid") String userid,
                             @PathVariable("sessionid") String sessionid,
                             @RequestHeader(name = HttpUtilities.TRACE_ID, required = false) String traceId,
                             @RequestHeader(name = "Debug", required = false) String debug,
                             @RequestHeader(name = "Accept", required = false) String accept,
                             HttpServletResponse response) {
        log.info("abilityCode [{}] twincode [{}] entitycode [{}] serviceCode [{}] traceId[{}] accept[{}] invoke start", abilityCode, twincode, servicecode, traceId, accept, userid, sessionid);

        try {
            Object result = a2AApiService.invokeTask(sendTaskRequest, abilityCode, twincode, entitycode, servicecode, accept, userid, sessionid, response);
            log.info("DigitalTwinApiController invokeTask completed! result = [{}]", objectMapper.writeValueAsString(result));

            // 若是调试模式，将traceId返回
            return addTraceId(debug, result);
        } catch (Exception e) {
            log.info("abilityCode [{}] twincode [{}] entitycode [{}] serviceCode [{}] traceId[{}] accept[{}] invoke Failed.e={}", abilityCode, twincode, servicecode, traceId, accept, e);

            Map<String, Object> map = ResponseToJsonUtil.toJSON(Response.failure(String.format("abilityCode [%s]  twincode [%s]  entitycode [%s] servicecode [%s] invoke Failed. Failed reason is [%s]", abilityCode, twincode, entitycode, servicecode, e.getMessage()))).toMap();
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
