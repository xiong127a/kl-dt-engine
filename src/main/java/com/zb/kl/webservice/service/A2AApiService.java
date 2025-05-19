package com.zb.kl.webservice.service;

import com.zb.kl.kldtmetadata.a2a.domain.message.JsonRpcRequest;

/**
 * A2A服务
 * @version 1.0
 * @description
 **/
public interface A2AApiService {
    /**
     * 执行孪生体服务
     *
     * @param jsonRpcRequest
     * @param abilitycode
     * @param entitycode
     * @param userid
     * @return
     * @throws Exception
     */
    Object invokeTask(JsonRpcRequest<?> jsonRpcRequest, String abilitycode, String entitycode, String userid) throws Exception;

}
