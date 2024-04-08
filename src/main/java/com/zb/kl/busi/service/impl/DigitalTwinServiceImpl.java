package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.constant.Constant;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.digital_system.definition.AbstractDigitalSystemAdapterProvider;
import com.zb.kl.kldtcommons.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem;
import com.zb.kl.kldtcommons.digital_system.instance.noah.test.FlightPathAspectModel;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.AspectModelManager;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalSystemManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.metadata.*;
import com.zb.kl.kldtcommons.skeleton.AspectModel;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.skeleton.DigitalTwinProperty;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.util.DigitalTwinJsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    private final DigitalTwinJsonUtil twinJsonUtil;

    private static final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    private static final BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();

    private static final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    @Override
    public boolean createDigitalTwin(String flowId, String twinId, String center) {
        String uniquerId = getUniquerId(flowId, twinId, center);

        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED_PREFIX, uniquerId);

        if (created) {
            log.warn("Center [{}] FlowId [{}] TwinId [{}] Already Exist !", center, flowId, twinId);

            return true;
        }

        boolean addSuccess = RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, uniquerId);

        if (!addSuccess) {
            log.error("Add DigitalTwin Center [{}] FlowId [{}] ,TwinId [{}] To Redis Error !", center, flowId, twinId);

            return false;
        }

        Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine(twinId);

        //objectMapper 解析失败
//        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);
        TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);

        if (!twinId.equals(twinningDefinition.getId())) {
            log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

            return false;
        }

        DigitalTwin twin = new DigitalTwin();
        twin.setId(twinId);
        twin.setFlowId(flowId);
        twin.setCenter(center);
        if (digitalTwinManager.hasEntity(twin)) {
            log.error("The twin [{}] already exist !", twinId);

            return false;
        }

        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });

        if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
            buildDigitalSystem(digitalSystemDefinitions);
        }

        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });

        if (CollUtil.isNotEmpty(aspectDefinitions)) {
            buildAspectModels(aspectDefinitions);
        }

        try {
            DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

            digitalTwin.setFlowId(flowId);
            digitalTwinManager.createEntity(digitalTwin);
            digitalTwinManager.initializeEntity(digitalTwin);
            digitalTwinManager.initializeDigitalTwin(digitalTwin);
            digitalTwinManager.startDigitalTwin(digitalTwin);
        } catch (Exception e) {
            log.error("From json define to create DigitalTwin error !", e);

            return false;
        }

        return true;
    }

    @NotNull
    private String getUniquerId(String flowId, String twinId, String center) {
        return center + "_" + flowId + "_" + twinId;
    }

    @Override
    public boolean createDigitalTwin(Map<String, Object> digitalTwinDefine, String flowId, String center) {
        TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);

        String twinId = twinningDefinition.getId();

        DigitalTwin twin = new DigitalTwin();
        twin.setId(twinId);
        twin.setFlowId(flowId);
        twin.setCenter(center);
        if (digitalTwinManager.hasEntity(twin)) {
            log.error("The twin [{}] already exist !", twinId);

            return false;
        }

        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });

        if (CollUtil.isEmpty(digitalSystemDefinitions)) {
            log.error("Lack digitalSystem definition info !");

            return false;
        }

        buildDigitalSystem(digitalSystemDefinitions);

        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });

        if (CollUtil.isEmpty(aspectDefinitions)) {
            log.error("Lack aspectModel definition info !");

            return false;
        }

        buildAspectModels(aspectDefinitions);

        try {
            DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

            digitalTwin.setFlowId(flowId);
            digitalTwinManager.createEntity(digitalTwin);
            digitalTwinManager.initializeEntity(digitalTwin);
            digitalTwinManager.initializeDigitalTwin(digitalTwin);
            digitalTwinManager.startDigitalTwin(digitalTwin);
        } catch (Exception e) {
            log.error("From json define to create DigitalTwin error !", e);

            return false;
        }

        return true;
    }

    private void buildAspectModels(List<AspectDefinition> aspectDefinitions) {
        AspectModel aspectModel;
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            try {
                aspectModel = new AspectModel();
                aspectModel.setId(aspectDefinition.getId());
                if (aspectModelManager.hasEntity(aspectModel)) {
                    continue;
                }

                aspectModel = aspectModelManager.fromDocument(aspectDefinition);

                aspectModelManager.createEntity(aspectModel);
                aspectModelManager.initializeEntity(aspectModel);
            } catch (Exception e) {
                log.error("From json define to create AspectModel error !", e);
            }
        }
    }

    private void buildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            DigitalSystem digitalSystem = new NoahDigitalSystem();
            digitalSystem.setId(systemDefinition.getDigitalSystemData().getId());

            if (digitalSystemManager.hasEntity(digitalSystem)) {
                log.warn("digitalSystemManager already had this digitalSystem, definition = {}", systemDefinition);

                continue;
            }

            try {
                digitalSystem = digitalSystemManager.fromDocument(systemDefinition);
            } catch (Exception e) {
                log.error(e.getMessage());
            }

            try {
                digitalSystemManager.createEntity(digitalSystem);
            } catch (Exception e) {
                log.error(e.getMessage());
            }
        }
    }

    @Override
    public boolean destroyDigitalTwin(String flowId, String twinId, String center) {
        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, getUniquerId(flowId, twinId, center));
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setFlowId(flowId);
        inputParam.setId(twinId);
        inputParam.setCenter(center);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("DigitalTwin FlowId [{}] twinId [{}] no exist !", flowId, twinId);

            return false;
        }

        digitalTwin.setPropertyDefinitionMap(null);
        digitalTwin.setPropertyBindingDefinitionMap(null);
        digitalTwin.setServiceDefinitionMap(null);
        digitalTwin.setServiceImplementationDefinitionMap(null);
        digitalTwin.setPropertyCollection(null);
        digitalTwin.setServiceHandlerCollection(null);

        try {
            digitalTwinManager.deleteEntity(inputParam);
        } catch (Exception e) {
            log.error("Remove Digital twin from Manager failed!", e);

            return false;
        }

        return true;
    }

    @Override
    public boolean offLineDigitalTwin(String flowId, String twinId, String center) {
        DigitalTwin param = new DigitalTwin();
        param.setFlowId(flowId);
        param.setId(twinId);
        param.setCenter(center);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(param);

        if (null != digitalTwin) {
            digitalTwin.setStatus(DigitalTwinStatus.DISABLE.getCode());

            return true;
        }

        return false;
    }

    @Override
    public boolean destroyAspectModel(String aspectModelId) {
        AspectModel param = new AspectModel();
        param.setId(aspectModelId);

        try {
            aspectModelManager.deleteEntity(param);

            return true;
        } catch (Exception e) {
            log.error("destroy aspect model error !", e);

            return false;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            for (Map<String, Object> map : digitalTwinList) {
                Object flowId = map.get("flowId");
                Object twinId = map.get("twinId");
                Object centerId = map.get("center");

                if (null == flowId || null == twinId || null == centerId) {
                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Necessary request argument lack !");
                }

                Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine("update_" + twinId);

                List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
                });

                if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
                    preBuildDigitalSystem(digitalSystemDefinitions);
                }

                List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
                });

                if (CollUtil.isNotEmpty(aspectDefinitions)) {
                    preBuildAspectModels(aspectDefinitions);
                }

                TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);

                preBuildDigitalTwin(twinningDefinition, String.valueOf(flowId));
            }

            return true;
        } catch (Exception e) {
            log.error("Pre create digital twin error !");
        }

        return false;
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, String flowId) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setFlowId(flowId);
        digitalTwinManager.preCreateEntity(digitalTwin);
        digitalTwin.preInitializeEntity();
        digitalTwinManager.initializeDigitalTwin(digitalTwin);
    }

    private void preBuildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(systemDefinition);

            digitalSystemManager.preCreateEntity(digitalSystem);
        }
    }

    private void preBuildAspectModels(List<AspectDefinition> aspectDefinitions) throws Exception {
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

            aspectModelManager.preCreateEntity(aspectModel);
            aspectModelManager.initializeEntity(aspectModel);
        }
    }

    @Override
    public boolean activeDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            TwinningDefinition twinningDefinition;
            DigitalTwin digitalTwin = new DigitalTwin();
            NoahDigitalSystem digitalSystem = new NoahDigitalSystem();
            for (Map<String, Object> map : digitalTwinList) {
                Object flowId = map.get("flowId");
                Object twinId = map.get("twinId");
                Object center = map.get("center");

                if (null == flowId || null == twinId || null == center) {
                    log.error("Lack necessary require argument !");

                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Lack necessary require argument !");
                }

                digitalTwin.setCenter(String.valueOf(center));
                digitalTwin.setFlowId(String.valueOf(flowId));
                digitalTwin.setId(String.valueOf(twinId));

                //销毁该数字模型关联适配器上的kafka消费者
                DigitalTwin originDigitalTwin = digitalTwinManager.getEntity(digitalTwin);

                TwinningDefinition originDefinition = originDigitalTwin.getTwinningDefinition();
                for (PropertyBindingDefinition propertyBinding : originDefinition.getPropertyBindings()) {
                    String digitalSystemId = propertyBinding.getDigitalSystemID();

                    if (StrUtil.isNotBlank(digitalSystemId)){
                        AspectModel originAspect = originDigitalTwin.getAspectModel(propertyBinding.getName());

                        if (originAspect instanceof FlightPathAspectModel){
                            ((FlightPathAspectModel) originAspect).getAdapter().destroyExecuteService();
                        }
                    }
                }

                DigitalTwin preDigitalTwin = digitalTwinManager.getPreEntity(digitalTwin);

                //替换线上孪生体管理器中的孪生体
                digitalTwinManager.startDigitalTwin(preDigitalTwin);
                digitalTwinManager.replaceEntity(preDigitalTwin);

                twinningDefinition = preDigitalTwin.getTwinningDefinition();

                for (PropertyBindingDefinition propertyBinding : twinningDefinition.getPropertyBindings()) {
                    String aspectId = propertyBinding.getAspectId();

                    if (StrUtil.isBlank(aspectId)) {
                        continue;
                    }

                    Optional<DigitalTwinProperty> twinProperty = preDigitalTwin.getPropertyCollection().values().stream()
                            .filter(digitalTwinProperty -> aspectId.equals(digitalTwinProperty.getAspectModel().getId()))
                            .findAny();

                    if (!twinProperty.isPresent()) {
                        log.error("Pre update digital twin lack aspect model !, pre update digital twin = [{}]", JSON.toJSONString(preDigitalTwin));

                        throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR, "Pre update digital twin lack aspect model !, pre update digital twin = " + JSON.toJSONString(preDigitalTwin));
                    }

                    AspectModel preAspectModel = twinProperty.get().getAspectModel();
                    //替换线上数字模型管理器中的数字模型
                    aspectModelManager.replaceEntity(preAspectModel);

                    //设置数字系统实例
                    String digitalSystemId = propertyBinding.getDigitalSystemID();
                    if (StrUtil.isNotBlank(digitalSystemId)) {
                        digitalSystem.setId(digitalSystemId);

                        DigitalSystem preDigitalSystem = digitalSystemManager.getPreEntity(digitalSystem);

                        preAspectModel.setDigitalTwin(preDigitalTwin);
                        preAspectModel.setDigitalTwinPropertyName(propertyBinding.getName());
                        preAspectModel.setProvider((AbstractDigitalSystemAdapterProvider) preDigitalSystem);

                        //替换线上数字系统管理器中的数字系统实例
                        digitalSystemManager.replaceEntity(preDigitalSystem);
                    }
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Replace product manager error !");
        }

        return false;
    }

}
