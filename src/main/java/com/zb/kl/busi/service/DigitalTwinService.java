package com.zb.kl.busi.service;

import java.util.List;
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
     * @param center 能力中心id
     * @return
     */
    boolean createDigitalTwin(String flowId, String twinId, String center);

    /**
     * 创建孪生体
     *
     * @param map
     * @param flowId
     * @param center
     * @return
     */
    boolean createDigitalTwin(Map<String, Object> map, String flowId,String center);

    /**
     * 根据 数字线程实例id+孪生体id 销毁孪生体
     *
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @param center 能力中心id
     * @return
     */
    boolean destroyDigitalTwin(String flowId, String twinId, String center);

    /**
     * 下线孪生体,孪生体状态改为不可用
     *
     * @param flowId 流程id
     * @param twinId 孪生体id
     * @param center 能力中心
     * @return
     */
    boolean offLineDigitalTwin(String flowId, String twinId, String center);

    /**
     * 根据数字模型id销毁数字模型
     *
     * @param aspectModelId
     * @return
     */
    boolean destroyAspectModel(String aspectModelId);

    /**
     * 孪生体更新时,根据孪生体定义信息,创建孪生体
     *
     * @param digitalTwinList
     * @return
     */
    boolean preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList);

    /**
     * 孪生体更新时,将新建出来的孪生体替换到真正运行的孪生体管理器中
     *
     * @param digitalTwinList
     * @return
     */
    boolean activeDigitalTwin(List<Map<String, Object>> digitalTwinList);
}
