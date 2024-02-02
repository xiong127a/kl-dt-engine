package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.constant.Constant;
import com.zb.kl.kldtcommons.metadata.AspectDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.managers.AspectModelManager;
import com.zb.kl.managers.DigitalTwinManager;
import com.zb.kl.redis.RedisUtil;
import com.zb.kl.skeleton.AspectModel;
import com.zb.kl.skeleton.DigitalTwin;
import com.zb.kl.util.DigitalTwinJsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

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
    public boolean createDigitalTwin(String twinName, String flowId, String twinId) {
        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (created) {
            log.warn("FlowId [{}] TwinId [{}] Already Exist !", flowId, twinId);

            return true;
        }

        boolean addSuccess = RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (!addSuccess) {
            log.error("Add DigitalTwin Name [{}], FlowId [{}] ,TwinId [{}] To Redis Error !", twinName, flowId, twinId);

            return false;
        }

        Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine(twinId);

        AspectModelManager aspectModelManager = AspectModelManager.getInstance();
        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });

        if (CollUtil.isNotEmpty(aspectDefinitions)) {

            for (AspectDefinition aspectDefinition : aspectDefinitions) {
                try {
                    AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

                    aspectModelManager.createEntity(aspectModel);
                    aspectModelManager.initializeEntity(aspectModel);
                    aspectModelManager.initializeDigitalTwin(aspectModel);
                } catch (Exception e) {
                    log.error("From json define to create AspectModel error !", e);
                }
            }
        }

        DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();
        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

        if (!twinId.equals(twinningDefinition.getId())) {
            log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

            return false;
        }

        try {
            DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

            digitalTwin.setFlowId(flowId);
            digitalTwinManager.createEntity(digitalTwin);
            digitalTwinManager.initializeEntity(digitalTwin);
            digitalTwinManager.initializeDigitalTwin(digitalTwin);
        } catch (Exception e) {
            log.error("From json define to create DigitalTwin error !", e);

            return false;
        }

        return true;
    }

    @Override
    public boolean destroyDigitalTwin(String twinName, String flowId, String twinId) {
        DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setName(twinName);
        inputParam.setFlowId(flowId);
        inputParam.setId(twinId);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("DigitalTwin Name [{}] FlowId [{}] twinId [{}] no exist !", twinName, flowId, twinId);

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

        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        return true;
    }

}
