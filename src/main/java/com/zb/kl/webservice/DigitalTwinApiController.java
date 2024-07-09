package com.zb.kl.webservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * @date 2024/1/26 17:03
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体API服务
 **/

@Slf4j
@RestController
@RequiredArgsConstructor
public class DigitalTwinApiController {
    private final DigitalTwinApiService digitalTwinApiService;

    private final ObjectMapper objectMapper;

    /**
     * 执行孪生体实体服务接口
     *
     * path: /digitaltwinCode/serviceCode
     *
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
    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceCode}")
    public Object invokeDigitalTwinService(@RequestBody Map<String, Object> params, @PathVariable("DigitalTwin") String twinCode, @PathVariable("ServiceCode") String serviceCode) {

        log.info("DigitalTwin [{}] serviceCode [{}] invoke start", twinCode, serviceCode);

        try {
            Object result = digitalTwinApiService.invokeDigitalTwinService(params, twinCode, serviceCode);

            log.info("DigitalTwinApiController invokeDigitalTwinService completed! result = [{}]", objectMapper.writeValueAsString(result));

            return result;
        } catch (Exception e) {
            log.error("DigitalTwin [{}] serviceCode [{}] invoke Failed. Failed reason is [{}]", twinCode, serviceCode, e.getMessage());

            return ResponseToJsonUtil.toJSON( Response.failure(String.format("DigitalTwin [%s] serviceCode [%s] invoke Failed. Failed reason is [%s]", twinCode, serviceCode, e.getMessage()))).toMap();
        }
    }

    /**
     * 执行资源服务接口
     *
     * path: /ResourceName/serviceCode
     *
     * {}
     *
     * @param params
     * @param resourceName
     * @param serviceCode
     * @return
     */
    @PostMapping("/dt/api/resource/{Resource}/Services/{serviceCode}")
    public Object invokeResourceService(@RequestBody Map<String, Object> params, @PathVariable("Resource") String resourceName, @PathVariable("serviceCode") String serviceCode) {
        try {
            log.info("Resources [{}] serviceCode [{}] invoke start", resourceName, serviceCode);

            Object result = digitalTwinApiService.invokeResourceService(params, resourceName, serviceCode);

            log.info("DigitalTwinApiController invokeResourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));

            return result;
        } catch (JsonProcessingException e) {
            log.error("Resources [{}] serviceCode [{}] invoke Failed. Failed reason is [{}]", resourceName, serviceCode, e.getMessage());

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute ResourceName [%s] serviceCode [%s] Error. Error reason is [%s]", resourceName, serviceCode, e.getMessage()))).toMap();
        }
    }
}
