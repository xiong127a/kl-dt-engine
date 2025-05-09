package com.zb.kl.webservice.service;

import com.zb.kl.kldtmetadata.a2a.domain.message.SendTaskRequest;

import javax.servlet.http.HttpServletResponse;

/**
 * A2A服务
 * @version 1.0
 * @description
 **/
public interface A2AApiService {
    /**
     * 执行孪生体服务
     *
     * @param sendTaskRequest
     * @param abilitycode
     * @param twinCode
     * @param entitycode
     * @param serviceCode
     * @param accept
     * @param userid
     * @param sessionid
     * @param response
     * @return
     * @throws Exception
     */
    Object invokeTask(SendTaskRequest sendTaskRequest, String abilitycode, String twinCode, String entitycode, String serviceCode, String accept, String userid, String sessionid, HttpServletResponse response) throws Exception;

}
