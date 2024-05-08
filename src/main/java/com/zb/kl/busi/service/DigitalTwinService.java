package com.zb.kl.busi.service;

import com.alibaba.fastjson.JSONObject;
import com.zb.kl.busi.dto.ServiceExecuteDto;
import com.zb.kl.kldtcommons.common.Response;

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
     * @param abilityId 能力中心id
     * @return
     */
    Response<Object> createDigitalTwin(String processCode, String twinId, String abilityId);

    /**
     * 根据 数字线程实例id+孪生体id 销毁孪生体
     *
     * @param processCode 流程id
     * @param twinId 孪生体id
     * @param abilityId 能力中心id
     * @param twinName 孪生体名称
     * @return
     */
    boolean destroyDigitalTwin(String processCode, String twinId, String abilityId, String twinName);

    /**
     * 下线孪生体,孪生体状态改为不可用
     *
     * @param processCode 流程id
     * @param twinId 孪生体id
     * @param abilityId 能力中心
     * @param status 状态:1-可用;2-不可用
     * @param twinName 孪生体名称
     * @return
     */
    boolean updateStatus(String processCode, String twinId, String abilityId, String status, String twinName);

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

    /**
     * 执行孪生体方法
     * @param serviceExecuteDto
     * @return
     */
    Response<JSONObject> executeTwinBody(ServiceExecuteDto serviceExecuteDto);

}
