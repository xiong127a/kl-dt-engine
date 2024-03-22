package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.constant.Constant;
import com.zb.kl.kldtcommons.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.AspectModelManager;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalSystemManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.metadata.AspectDefinition;
import com.zb.kl.kldtcommons.metadata.DigitalSystemDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.skeleton.AspectModel;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.util.DigitalTwinJsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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

    private final DigitalTwinJsonUtil twinJsonUtil;

    @Override
    public boolean createDigitalTwin(String flowId, String twinId) {
        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (created) {
            log.warn("FlowId [{}] TwinId [{}] Already Exist !", flowId, twinId);

            return true;
        }

        boolean addSuccess = RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (!addSuccess) {
            log.error("Add DigitalTwin FlowId [{}] ,TwinId [{}] To Redis Error !", flowId, twinId);

            return false;
        }

        Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine(twinId);

        BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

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
        if (digitalTwinManager.hasEntity(twin)) {
            log.error("The twin [{}] already exist !", twinId);

            return false;
        }

        BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();
        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });

        if (CollUtil.isEmpty(digitalSystemDefinitions)) {
            log.error("Lack digitalSystem definition info !");

            return false;
        }

        buildDigitalSystem(digitalSystemManager, digitalSystemDefinitions);

        BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();
        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });

        if (CollUtil.isEmpty(aspectDefinitions)) {
            log.error("Lack aspectModel definition info !");

            return false;
        }

        buildAspectModels(aspectModelManager, aspectDefinitions);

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

    @Override
    public boolean createDigitalTwin(Map<String, Object> digitalTwinDefine,String flowId) {
        BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

        TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);

        String twinId = twinningDefinition.getId();


        DigitalTwin twin = new DigitalTwin();
        twin.setId(twinId);
        twin.setFlowId(flowId);
        if (digitalTwinManager.hasEntity(twin)) {
            log.error("The twin [{}] already exist !", twinId);

            return false;
        }

        BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();
        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });

        if (CollUtil.isEmpty(digitalSystemDefinitions)) {
            log.error("Lack digitalSystem definition info !");

            return false;
        }

        buildDigitalSystem(digitalSystemManager, digitalSystemDefinitions);

        BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();
        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });

        if (CollUtil.isEmpty(aspectDefinitions)) {
            log.error("Lack aspectModel definition info !");

            return false;
        }

        buildAspectModels(aspectModelManager, aspectDefinitions);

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

    private void buildAspectModels(BaseManager<AspectModel, AspectDefinition> aspectModelManager, List<AspectDefinition> aspectDefinitions) {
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

    private void buildDigitalSystem(BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager, List<DigitalSystemDefinition> digitalSystemDefinitions) {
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
    public boolean destroyDigitalTwin(String flowId, String twinId) {
        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setFlowId(flowId);
        inputParam.setId(twinId);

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
    public boolean offLineDigitalTwin(String flowId, String twinId) {
        BaseManager<DigitalTwin, TwinningDefinition> twinManager = DigitalTwinManager.getInstance();

        DigitalTwin param = new DigitalTwin();
        param.setFlowId(flowId);
        param.setId(twinId);

        DigitalTwin digitalTwin = twinManager.getEntity(param);

        if (null != digitalTwin) {
            digitalTwin.setStatus(DigitalTwinStatus.DISABLE.getCode());

            return true;
        }

        return false;
    }

    @Override
    public boolean destroyAspectModel(String aspectModelId) {
        AspectModelManager aspectModelManager = AspectModelManager.getInstance();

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

}
