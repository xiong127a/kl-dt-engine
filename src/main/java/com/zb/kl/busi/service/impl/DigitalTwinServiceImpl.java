package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.dto.ServiceExecuteDto;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.Response;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.digital_system.definition.*;
import com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem;
import com.zb.kl.kldtcommons.digital_system.instance.noah.test.FlightPathAspectModel;
import com.zb.kl.kldtcommons.entity.dto.RequestParamDto;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.AspectModelManager;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalSystemManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.metadata.*;
import com.zb.kl.kldtcommons.parser.managers.InternalDigitalSystemManager;
import com.zb.kl.kldtcommons.skeleton.AspectModel;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.mapper.DigitalTwinMapper;
import com.zb.kl.util.DigitalTwinJsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Map;

/**
 * @date 2024/1/24 16:20
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@RequiredArgsConstructor
@Service
public class DigitalTwinServiceImpl implements DigitalTwinService {
    private final ObjectMapper objectMapper;

    private final DigitalTwinMapper digitalTwinMapper;

    @Value("${digitaltwin.gatewayUrl}")
    private String gatewayUrl;

    private final DigitalTwinJsonUtil twinJsonUtil;

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    private final BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();

    private final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    private final InternalDigitalSystemManager digitalSystemParser;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Response<Object> createDigitalTwin(String processCode, String twinId, String abilityId) {
        String uniquerId = getUniquerId(abilityId, processCode, twinId);

        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED, uniquerId);

        if (created) {
            log.warn("AbilityId [{}] ProcessCode [{}] TwinId [{}] Already Exist !", abilityId, processCode, twinId);

            return Response.failure("AbilityId [" + abilityId + "] ProcessCode [" + processCode + "] TwinId [" + twinId + "] Already Exist !");
        }

        Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine(twinId);

        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);
        if (!twinId.equals(twinningDefinition.getId())) {
            log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

            return Response.failure("Transfer twinId with define twinId is different ! Transfer TwinId [" + twinId + "] define TwinId [" + twinningDefinition.getId() + "]");
        }

        DigitalTwin twin = new DigitalTwin();
        twin.setAbility(abilityId);
        twin.setProcessCode(processCode);
        twin.setName(twinningDefinition.getName());

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twin);
        if (null != digitalTwin && null != digitalTwin.getId()) {
            digitalTwin.startDigitalTwin();

            log.info("Digital twin enabled completed !");

            return Response.success("Digital twin enabled completed !");
        }

        Response<Object> failure = build(processCode, digitalTwinDefine, twinningDefinition);
        if (failure != null) {
            return failure;
        }

        RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED, uniquerId);

        return Response.success("Create digital twin completed !");
    }

    @Nullable
    private Response<Object> build(String processCode, Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) {
        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });
        if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
            try {
                buildDigitalSystem(digitalSystemDefinitions);
            } catch (Exception e) {
                log.error("From json define to create DigitalSystem error !", e);

                return Response.failure("From json define to create DigitalSystem error !");
            }
        }

        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });
        if (CollUtil.isNotEmpty(aspectDefinitions)) {
            try {
                buildAspectModels(aspectDefinitions);
            } catch (Exception e) {
                log.error("From json define to create AspectModel error !", e);

                return Response.failure("From json define to create AspectModel error !");
            }
        }

        try {
            buildDigitalTwin(processCode, twinningDefinition);
        } catch (Exception e) {
            log.error("From json define to create DigitalTwin error !", e);

            return Response.failure("From json define to create DigitalTwin error !");
        }

        return null;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            for (Map<String, Object> map : digitalTwinList) {
                Object processCode = map.get("processCode") != null ? map.get("processCode") : map.get("flowId");
                Object twinId = map.get("twinId");
                Object abilityId = map.get("abilityId") != null ? map.get("abilityId") : map.get("center");

                if (null == abilityId || null == processCode || null == twinId) {
                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Lack necessary request argument !");
                }

                Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine("update_" + twinId);

                TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);
                if (!twinId.equals(twinningDefinition.getId())) {
                    log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

                    return false;
                }

                List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
                });
                if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
                    try {
                        preBuildDigitalSystem(digitalSystemDefinitions);
                    } catch (Exception e) {
                        throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre create digital system error !");
                    }
                }

                List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
                });
                if (CollUtil.isNotEmpty(aspectDefinitions)) {
                    try {
                        preBuildAspectModels(aspectDefinitions);
                    } catch (Exception e) {
                        throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre create aspect model error !");
                    }
                }

                try {
                    preBuildDigitalTwin(twinningDefinition, String.valueOf(processCode));
                } catch (Exception e) {
                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre create digital twin error !");
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Pre create digital twin error !");
        }

        return false;
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, String processCode) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setProcessCode(processCode);
        digitalTwinManager.preCreateEntity(digitalTwin);
    }

    private void preBuildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            Map<String, Object> digitalSystemConnParam = systemDefinition.getDigitalSystemConnParam();

            Object id = digitalSystemConnParam.get("id");
            Object dbType = digitalSystemConnParam.get("dbType");
            Object connectionParams = digitalSystemConnParam.get("connectionParams");

            if (null == id || null == dbType || null == connectionParams) {
                log.error("Digital system definition Lack id or dbType or connectionParams !");

                throw new StatusCodeException(StatusCode.E_INTERNAL_ERROR, "Digital system definition Lack id or dbType or connectionParams !");
            }

            setDigitalSystemData(systemDefinition, id, dbType);

            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(systemDefinition);

            digitalSystemManager.preCreateEntity(digitalSystem);
        }
    }

    private void preBuildAspectModels(List<AspectDefinition> aspectDefinitions) throws Exception {
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

            aspectModelManager.preCreateEntity(aspectModel);
        }
    }

    @Override
    public boolean activeDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            for (Map<String, Object> map : digitalTwinList) {
                Object processCode = map.get("processCode") != null ? map.get("processCode") : map.get("flowId");
                Object twinName = map.get("twinName");
                Object abilityId = map.get("abilityId") != null ? map.get("abilityId") : map.get("center");

                if (null == processCode || null == twinName || null == abilityId) {
                    log.error("Lack necessary require argument !");

                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Lack necessary require argument !");
                }

                DigitalTwin digitalTwinInputParam = new DigitalTwin();
                digitalTwinInputParam.setAbility(String.valueOf(abilityId));
                digitalTwinInputParam.setProcessCode(String.valueOf(processCode));
                digitalTwinInputParam.setName(String.valueOf(twinName));

                DigitalTwin preDigitalTwin = digitalTwinManager.getPreEntity(digitalTwinInputParam);
                TwinningDefinition twinningDefinition = preDigitalTwin.getTwinningDefinition();

                for (PropertyBindingDefinition propertyBinding : twinningDefinition.getPropertyBindings()) {
                    if (activeAspectModel(propertyBinding)) {
                        continue;
                    }

                    activeDigitalSystem(propertyBinding);
                }

                DigitalTwin originDigitalTwin = digitalTwinManager.getEntity(digitalTwinInputParam);
                destroyKafkaConsume(originDigitalTwin);
                digitalTwinManager.cleanupEntity(originDigitalTwin);

                digitalTwinManager.initializeEntity(preDigitalTwin);
                preDigitalTwin.startDigitalTwin();
                digitalTwinManager.replaceEntity(preDigitalTwin);
            }

            return true;
        } catch (Exception e) {
            log.error("Replace product manager error !");
        }

        return false;
    }

    /**
     * 销毁原来数字模型绑定的kafka消费者
     *
     * @param originDigitalTwin
     */
    private void destroyKafkaConsume(DigitalTwin originDigitalTwin) {
        TwinningDefinition originDefinition = originDigitalTwin.getTwinningDefinition();
        for (PropertyBindingDefinition propertyBinding : originDefinition.getPropertyBindings()) {
            String digitalSystemId = propertyBinding.getDigitalSystemID();

            if (StrUtil.isNotBlank(digitalSystemId)) {
                AspectModel originAspect = originDigitalTwin.getAspectModel(propertyBinding.getName());

                if (originAspect instanceof FlightPathAspectModel) {
                    ((FlightPathAspectModel) originAspect).getAdapter().destroyExecuteService();
                }
            }
        }
    }

    /**
     * 替换数字系统实例
     * @param propertyBinding
     * @throws Exception
     */
    private void activeDigitalSystem(PropertyBindingDefinition propertyBinding) throws Exception {
        String digitalSystemId = propertyBinding.getDigitalSystemID();
        if (StrUtil.isNotBlank(digitalSystemId)) {
            NoahDigitalSystem digitalSystemInputParam = new NoahDigitalSystem();
            digitalSystemInputParam.setId(digitalSystemId);

            DigitalSystem preDigitalSystem = digitalSystemManager.getPreEntity(digitalSystemInputParam);
            DigitalSystem originDigitalSystem = digitalSystemManager.getEntity(digitalSystemInputParam);

            digitalSystemManager.replaceEntity(preDigitalSystem);
            digitalSystemManager.cleanupEntity(originDigitalSystem);
        }
    }

    private boolean activeAspectModel(PropertyBindingDefinition propertyBinding) throws Exception {
        String aspectId = propertyBinding.getAspectId();

        if (StrUtil.isBlank(aspectId)) {
            log.error("Digital twin propertyBinding lack aspectId !");

            return true;
        }

        AspectModel aspectModelInputParam = new AspectModel();
        aspectModelInputParam.setId(aspectId);

        AspectModel originAspectModel = aspectModelManager.getEntity(aspectModelInputParam);
        AspectModel preAspectModel = aspectModelManager.getPreEntity(aspectModelInputParam);

        aspectModelManager.replaceEntity(preAspectModel);
        aspectModelManager.cleanupEntity(originAspectModel);

        return false;
    }

    @NotNull
    private String getUniquerId(String abilityId, String processCode, String twinId) {
        return abilityId + "_" + processCode + "_" + twinId;
    }

    private void buildDigitalTwin(String processCode, TwinningDefinition twinningDefinition) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setProcessCode(processCode);
        digitalTwinManager.createEntity(digitalTwin);
        digitalTwinManager.initializeEntity(digitalTwin);
        digitalTwin.startDigitalTwin();

        log.info("Build digital twin completed ! twinName = [{}]", digitalTwin.getName());
    }

    private void buildAspectModels(List<AspectDefinition> aspectDefinitions) throws Exception {
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            AspectModel aspectModel = new AspectModel();
            aspectModel.setId(aspectDefinition.getId());
            if (aspectModelManager.hasEntity(aspectModel)) {
                log.warn("AspectModelManager already had this aspectModel !");

                continue;
            }

            aspectModel = aspectModelManager.fromDocument(aspectDefinition);
            aspectModelManager.createEntity(aspectModel);
        }
    }

    private void buildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            Map<String, Object> digitalSystemConnParam = systemDefinition.getDigitalSystemConnParam();

            Object id = digitalSystemConnParam.get("id");
            Object dbType = digitalSystemConnParam.get("dbType");
            Object connectionParams = digitalSystemConnParam.get("connectionParams");

            if (null == id || null == dbType || null == connectionParams) {
                log.error("Digital system definition Lack id or dbType or connectionParams !");

                throw new StatusCodeException(StatusCode.E_INTERNAL_ERROR, "Digital system definition Lack id or dbType or connectionParams !");
            }

            DigitalSystem inputParam = new NoahDigitalSystem();
            inputParam.setId(Convert.toStr(id));
            if (digitalSystemManager.hasEntity(inputParam)) {
                log.warn("DigitalSystemManager already had this digitalSystem, definition = {}", systemDefinition);

                continue;
            }

            setDigitalSystemData(systemDefinition, id, dbType);

            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(systemDefinition);
            digitalSystemManager.createEntity(digitalSystem);
        }
    }

    private void setDigitalSystemData(DigitalSystemDefinition systemDefinition, Object id, Object dbType) throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        DigitalSystemData digitalSystemData = new DigitalSystemData();

        String dbTypeStr = Convert.toStr(dbType);
        digitalSystemData.setDigitalSystemCode(dbTypeStr);
        digitalSystemData.setId(Convert.toStr(id));
        String digitalSystemPath = digitalSystemParser.get(dbTypeStr).getSkeleton();
        digitalSystemData.setDigitalSystemPath(digitalSystemPath);
        digitalSystemData.setDigitalSystemConnectionPath(Class.forName(digitalSystemPath).asSubclass(DigitalSystem.class).newInstance().getTypeClass().getName());

        systemDefinition.setDigitalSystemData(digitalSystemData);
    }

    @Override
    public boolean destroyDigitalTwin(String processCode, String twinId, String abilityId, String twinName) {
        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED, getUniquerId(abilityId, processCode, twinId));
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setProcessCode(processCode);
        inputParam.setId(twinId);
        inputParam.setAbility(abilityId);
        inputParam.setName(twinName);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("DigitalTwin processCode [{}] twinId [{}] no exist !", processCode, twinId);

            return false;
        }

        digitalTwinManager.cleanupEntity(digitalTwin);

        try {
            digitalTwinManager.deleteEntity(inputParam);
        } catch (Exception e) {
            log.error("Remove Digital twin from Manager failed!", e);

            return false;
        }

        return true;
    }

    @Override
    public boolean updateStatus(String processCode, String twinId, String abilityId, String status, String twinName) {
        DigitalTwin digitalTwinInputParam = new DigitalTwin();
        digitalTwinInputParam.setProcessCode(processCode);
        digitalTwinInputParam.setId(twinId);
        digitalTwinInputParam.setAbility(abilityId);
        digitalTwinInputParam.setName(twinName);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(digitalTwinInputParam);

        if (null != digitalTwin && String.valueOf(DigitalTwinStatus.INITIALIZE_DIGITAL.getCode()).equals(status)) {
            digitalTwin.setStatus(DigitalTwinStatus.DISABLE.getCode());

            return true;
        } else {
            log.error("DigitalTwinService offLineDigitalTwin error ! Digital Twin not exist !");

            return false;
        }
    }

    @Override
    public boolean destroyAspectModel(String aspectModelId) {
        AspectModel param = new AspectModel();
        param.setId(aspectModelId);

        try {
            aspectModelManager.cleanupEntity(aspectModelManager.getEntity(param));
            aspectModelManager.deleteEntity(param);

            return true;
        } catch (Exception e) {
            log.error("Destroy aspect model error !", e);

            return false;
        }
    }

    /**
     * 执行孪生体方法
     *
     * @param serviceExecuteDto
     * @return
     */
    @Override
    public Response<JSONObject> executeTwinBody(ServiceExecuteDto serviceExecuteDto) {
        String resultStr = null;
        try {
            String twinId = serviceExecuteDto.getTwinId();
            //通过twin尖查询已上线的数字线程code
            List<Long> processCodeList = digitalTwinMapper.getRunningProcessCodeByTwinId(twinId);
            if (CollUtil.isEmpty(processCodeList)) {
                return Response.failure("没有使用该孪生体节点且已上线的数字线程,twinId=" + twinId);
            }
            /*
             *  一个孪生体可能在多个数字线程中编排，查询出后取一条数字线程code进行网关调用
             */
            RequestParamDto requestParamDto = getRequestParamDto(serviceExecuteDto, processCodeList);

            String url = gatewayUrl + "/gateway/invoke";
            log.info("通过网关调用孪生体执行引擎服务开始,url={},入参={}", url, JSON.toJSON(requestParamDto));
            resultStr = HttpUtil.post(url, JSON.toJSONString(requestParamDto));
            JSONObject resultObj = JSONObject.parseObject(resultStr);

            log.info("通过网关调用孪生体执行引擎服务结束,出参={}", resultObj);

            String failedMessage = "execute failed !";
            //网关调用成功
            if (Convert.toBool(resultObj.get("success"))){
                Object gateDataObj = resultObj.get("data");

                if (null != gateDataObj){
                    JSONObject gatewayDataJSONObj = JSON.parseObject(Convert.toStr(gateDataObj));

                    //网关调用引擎执行成功
                    if (Response.COMMON_SUCCESS == Convert.toInt(gatewayDataJSONObj.get("code"))){
                        Object engineDataObj = gatewayDataJSONObj.get("data");

                        if (null != engineDataObj){
                            return Response.success(JSONObject.parseObject(Convert.toStr(engineDataObj)));
                        }
                    }
                }
            }

            return Response.failure(failedMessage);
        } catch (Exception e) {
            return Response.failure("执行失败,原因为：" + resultStr);
        }
    }

    private RequestParamDto getRequestParamDto(ServiceExecuteDto serviceExecuteDto, List<Long> processCodeList) {
        Map<String, Object> engineParams = serviceExecuteDto.getEngineParams();
        engineParams.put("abilityId", serviceExecuteDto.getAbilityId());
        engineParams.put("entityId", serviceExecuteDto.getEntityId());
        String method = "/kunlun/dt/api/entity/" + serviceExecuteDto.getTwinName() + "/Services/" + serviceExecuteDto.getServiceName();

        return RequestParamDto.builder()
                .processCode(processCodeList.get(0))
                .abilityId(serviceExecuteDto.getAbilityId())
                .twinId(serviceExecuteDto.getTwinId())
                .port("7667")
                .requestType("POST")
                .method(method)
                .params(JSON.toJSONString(serviceExecuteDto.getEngineParams()))
                .build();
    }
}
