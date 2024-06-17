package com.zb.kl.webservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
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
     * path: /digitalTwinName/serviceName
     *
     * {
     *     "entityId": "demo_twin202405101016",
     *     "abilityId" : "12771259453344"
     * }
     *
     * @param params
     * @param dtName
     * @param serviceName
     * @return
     */
    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceName}")
    public Object invokeDigitalTwinService(@RequestBody Map<String, Object> params, @PathVariable("DigitalTwin") String dtName, @PathVariable("ServiceName") String serviceName) {

        log.info("DigitalTwin [{}] serviceName [{}] invoke start", dtName, serviceName);

        try {
            Object result = digitalTwinApiService.invokeDigitalTwinService(params, dtName, serviceName);

            log.info("DigitalTwinApiController invokeDigitalTwinService completed! result = [{}]", objectMapper.writeValueAsString(result));

            return result;
        } catch (Exception e) {
            log.error("DigitalTwin [{}] serviceName [{}] invoke Failed. Failed reason is [{}]", dtName, serviceName, e.getMessage());
        }

        return null;
    }

    /**
     * 执行资源服务接口
     *
     * path: /ResourceName/serviceName
     *
     * {}
     *
     * @param params
     * @param resourceName
     * @param serviceName
     * @return
     */
    @PostMapping("/dt/api/resource/{Resource}/Services/{ServiceName}")
    public Object invokeResourceService(@RequestBody Map<String, Object> params, @PathVariable("Resource") String resourceName, @PathVariable("ServiceName") String serviceName) {
        log.info("Resources [{}] serviceName [{}] invoke start", resourceName, serviceName);

        Object result = digitalTwinApiService.invokeResourceService(params, resourceName, serviceName);

        try {
            log.info("DigitalTwinApiController invokeResourceService completed ! result = [{}]", objectMapper.writeValueAsString(result));
        } catch (JsonProcessingException e) {
            log.error("Resources [{}] serviceName [{}] invoke Failed. Failed reason is [{}]", resourceName, serviceName, e.getMessage());
        }

        return result;
    }
}
