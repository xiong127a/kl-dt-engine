package com.zb.kl.webservice.service;

import javax.servlet.http.HttpServletResponse;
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
     * @param twinCode
     * @param serviceCode
     * @return
     * @throws Exception
     */
    Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode, HttpServletResponse response) throws Exception;

    /**
     * 执行资源服务
     *
     * @param params
     * @param resourceName
     * @param serviceCode
     * @return
     */
    Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceCode);

    Object invokeDatasourceService(Map<String, Object> params, String datasourceInstanceId, String serviceCode);

    Object invokeAspectModelService(Map<String, Object> params, String abilityCode, String twinCode, String entityCode, String propCode, String serviceCode, HttpServletResponse response) throws Exception;
}
