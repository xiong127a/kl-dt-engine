package com.zb.kl.busi.service;

/**
 * @date 2024/1/24 16:20
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体服务
 **/
public interface DigitalTwinService {
    /**
     * 根据 数字线程实例id+孪生体id 创建孪生体
     *
     *
     * @param twinName 孪生体名称
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @return
     */
    boolean createDigitalTwin(String twinName, String flowId, String twinId);

    /**
     * 根据 数字线程实例id+孪生体id 销毁孪生体
     *
     *
     * @param twinName 孪生体名称
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @return
     */
    boolean destroyDigitalTwin(String twinName, String flowId, String twinId);
}
