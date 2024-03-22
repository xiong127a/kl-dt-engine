package com.zb.kl.busi.service;

import java.util.Map;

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
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @return
     */
    boolean createDigitalTwin(String flowId, String twinId);

    /**
     * 创建孪生体
     *
     * @param map
     * @param flowId
     * @return
     */
    boolean createDigitalTwin(Map<String,Object> map,String flowId);

    /**
     * 根据 数字线程实例id+孪生体id 销毁孪生体
     *
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @return
     */
    boolean destroyDigitalTwin(String flowId, String twinId);

    /**
     * 下线孪生体,孪生体状态改为不可用
     *
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @return
     */
    boolean offLineDigitalTwin(String flowId, String twinId);

    /**
     * 根据数字模型id销毁数字模型
     *
     * @param aspectModelId
     * @return
     */
    boolean destroyAspectModel(String aspectModelId);
}
