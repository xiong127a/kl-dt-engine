package com.zb.kl.webservice;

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

    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceName}")
    public Object invoke(@RequestBody Map<String, Object> params, @PathVariable("DigitalTwin") String dtName, @PathVariable("ServiceName") String serviceName) {

        log.info("DigitalTwin [{}] ServiceName [{}] Invoke Start", dtName, serviceName);

        Object result = digitalTwinApiService.invoke(params, dtName, serviceName);

        log.info("DigitalTwinApiController invoke completed ! result = [{}]", result);

        return result;
    }
}
