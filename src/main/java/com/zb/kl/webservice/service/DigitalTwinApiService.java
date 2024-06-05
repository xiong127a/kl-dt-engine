package com.zb.kl.webservice.service;

import java.util.Map;

/**
 * @date 2024/4/11 15:25
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface DigitalTwinApiService {
    /**
     * 执行孪生体服务
     *
     * @param params
     * @param dtName
     * @param serviceName
     * @return
     * @throws Exception
     */
    Object invokeDigitalTwinService(Map<String, Object> params, String dtName, String serviceName) throws Exception;

    /**
     * 执行资源服务
     *
     * @param params
     * @param resourceName
     * @param serviceName
     * @return
     */
    Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceName);
}
