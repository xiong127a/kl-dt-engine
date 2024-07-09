package com.zb.kl.busi.service;

import com.zb.kl.kldtcommons.utils.response.Response;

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
     * @param processCode 流程id
     * @param twinId 孪生体id
     * @param abilityCode 能力中心id
     * @return
     * @throws Exception
     */
    Response<Object> createDigitalTwin(String processCode, String twinId, String abilityCode) throws Exception;

    /**
     * 根据 数字线程实例id+孪生体id 销毁孪生体
     * @param processCode
     * @param twinId
     * @param abilityCode
     * @param twinCode
     * @throws Exception
     */
    void destroyDigitalTwin(String processCode, String twinId, String abilityCode, String twinCode) throws Exception;

    /**
     * 下线孪生体,孪生体状态改为不可用
     *
     * @param processCode 流程id
     * @param twinId 孪生体id
     * @param abilityCode 能力中心
     * @param status 状态:1-可用;2-不可用
     * @param twinCode 孪生体名称
     * @return
     * @throws Exception
     */
    void updateStatus(String processCode, String twinId, String abilityCode, String status, String twinCode) throws Exception;

    /**
     * 孪生体更新时,根据孪生体定义信息,创建孪生体
     *
     * @param digitalTwinList
     * @throws Exception
     */
    void preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList) throws Exception;

    /**
     * 孪生体更新时,将新建出来的孪生体替换到真正运行的孪生体管理器中
     *
     * @param digitalTwinList
     * @throws Exception
     */
    void activeDigitalTwin(List<Map<String, Object>> digitalTwinList) throws Exception;
}
