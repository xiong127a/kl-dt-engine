package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtconnector.noah.NoahDigitalSystem;
import com.zb.kl.kldtconnector.noah.model.FlightPathAspectModel;
import com.zb.kl.kldtmetadata.metadata.AspectDefinition;
import com.zb.kl.kldtmetadata.metadata.DigitalSystemDefinition;
import com.zb.kl.kldtmetadata.metadata.PropertyBindingDefinition;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.entity.FullTwinDefinition;
import com.zb.kl.kldtskeleton.managers.AspectModelManager;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.FullTwinDefinitionMapper;
import com.zb.kl.kldtskeleton.parser.managers.InternalDigitalSystemManager;
import com.zb.kl.kldtskeleton.skeleton.AspectModel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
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

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    private final BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();

    private final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    private final InternalDigitalSystemManager digitalSystemParser;

    private final FullTwinDefinitionMapper definitionMapper;

//    @Transactional(rollbackFor = Exception.class)
    @Override
    public Response<Object> createDigitalTwin(String processCode, String twinId, String abilityCode) throws Exception {
        String uniquerId = getUniquerId(abilityCode, processCode, twinId);

        FullTwinDefinition fullTwinDefinition = definitionMapper.selectByTwinIdAndType(twinId,0);

        if (null == fullTwinDefinition || null == fullTwinDefinition.getDefinition()){
            log.error("Twin id [{}] definition cannot be blank", twinId);

            throw CommonException.error(String.format("Twin id [%s] definition cannot be blank", twinId));
        }

        Map<String, Object> digitalTwinDefine = objectMapper.readValue(fullTwinDefinition.getDefinition(), new TypeReference<>() {
        });

        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

        IgniteCacheUtil.addValue(getTwinDefinitionRedisKey(abilityCode, twinningDefinition.getCode()), objectMapper.writeValueAsString(twinningDefinition));

        DigitalTwin twin = new DigitalTwin();
        twin.setAbilityCode(abilityCode);
        twin.setProcessCode(processCode);
        twin.setCode(twinningDefinition.getCode());

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twin);
        if (null != digitalTwin && null != digitalTwin.getId()) {
            digitalTwin.onLineDigitalTwin();

            log.info("Digital twin enabled completed! Twin name = [{}]", digitalTwin.getCode());

            return Response.success("Digital twin enabled completed! Twin name = [{}]", digitalTwin.getCode());
        }

        build(processCode, digitalTwinDefine, twinningDefinition);

        IgniteCacheUtil.addSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, uniquerId);

        return Response.success("Create digital twin completed!");
    }

    private void build(String processCode, Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) throws Exception {
        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<>() {
        });
        if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
            buildDigitalSystem(digitalSystemDefinitions);
        }

        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<>() {
        });

        buildDigitalTwin(processCode, twinningDefinition, aspectDefinitions);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList) throws Exception {
        for (Map<String, Object> map : digitalTwinList) {
            Object processCode = map.get("processCode");
            Object twinId = map.get("twinId");
            Object abilityCode = map.get("abilityCode");

            if (null == abilityCode || null == processCode || null == twinId) {
                throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, String.format("Lack necessary request argument! " +
                        "abilityCode = [%s] processCode = [%s] twinId = [%s]", abilityCode, processCode, twinId));
            }

            FullTwinDefinition fullTwinDefinition = definitionMapper.selectByTwinIdAndType(Convert.toStr(twinId), 1);

            if (null == fullTwinDefinition || null == fullTwinDefinition.getDefinition()){
                log.error("Twin id [{}] definition cannot be blank", twinId);

                throw CommonException.error(String.format("Twin id [%s] definition cannot be blank", twinId));
            }

            Map<String, Object> digitalTwinDefine = objectMapper.readValue(fullTwinDefinition.getDefinition(), new TypeReference<>() {
            });

            TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

            List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<>() {
            });
            if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
                preBuildDigitalSystem(digitalSystemDefinitions);
            }

            List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<>() {
            });
            if (CollUtil.isNotEmpty(aspectDefinitions)) {
                preBuildAspectModels(aspectDefinitions);
            }

            preBuildDigitalTwin(twinningDefinition, String.valueOf(processCode));
        }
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
                log.error("Digital system definition lack necessary params!");

                throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                        String.format("Digital system definition lack necessary params! id = [%s] dbType = [%s] connectionParams = [%s]", id, dbType, connectionParams));
            }

            DigitalSystemDefinition digitalSystemDefinition = digitalSystemParser.get(Convert.toStr(dbType));
            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(digitalSystemDefinition);
            digitalSystem.setId(Convert.toStr(id));

            digitalSystemManager.preCreateEntity(digitalSystem);
        }
    }

    private void preBuildAspectModels(List<AspectDefinition> aspectDefinitions) throws Exception {
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

            aspectModelManager.preCreateEntity(aspectModel);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void activeDigitalTwin(List<Map<String, Object>> digitalTwinList) throws Exception {
        for (Map<String, Object> map : digitalTwinList) {
            Object processCode = map.get("processCode");
            Object twinCode = map.get("twinCode");
            Object abilityCode = map.get("abilityCode");

            if (null == processCode || null == twinCode || null == abilityCode) {
                log.error("Lack necessary require argument !");

                throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, String.format("Lack necessary require argument! " +
                        "processCode = [%s] twinCode = [%s] abilityCode = [%s]", processCode, twinCode, abilityCode));
            }

            DigitalTwin digitalTwinInputParam = new DigitalTwin();
            digitalTwinInputParam.setAbilityCode(String.valueOf(abilityCode));
            digitalTwinInputParam.setProcessCode(String.valueOf(processCode));
            digitalTwinInputParam.setCode(String.valueOf(twinCode));

            DigitalTwin preDigitalTwin = digitalTwinManager.getPreEntity(digitalTwinInputParam);
            TwinningDefinition twinningDefinition = preDigitalTwin.getTwinningDefinition();

            for (PropertyBindingDefinition propertyBinding : twinningDefinition.getPropertyBindings()) {
                activeAspectModel(propertyBinding);
                activeDigitalSystem(propertyBinding);
            }

            DigitalTwin originDigitalTwin = digitalTwinManager.getEntity(digitalTwinInputParam);
            destroyKafkaConsume(originDigitalTwin);
            digitalTwinManager.cleanupEntity(originDigitalTwin);

            digitalTwinManager.initializeEntity(preDigitalTwin);
            //TODO digital twin state need handle again
            preDigitalTwin.startDigitalTwin();
            digitalTwinManager.replaceEntity(preDigitalTwin);

            IgniteCacheUtil.addValue(getTwinDefinitionRedisKey(abilityCode, preDigitalTwin.getCode()), objectMapper.writeValueAsString(preDigitalTwin.getTwinningDefinition()));
        }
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
                AspectModel originAspect = originDigitalTwin.getAspectModel(propertyBinding.getCode());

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

    private void activeAspectModel(PropertyBindingDefinition propertyBinding) throws Exception {
        String aspectId = propertyBinding.getAspectId();

        if (StrUtil.isBlank(aspectId)) {
            log.error("Digital twin propertyBinding lack aspectId!");

            throw StatusCodeException.error(StatusCode.E_LACK_PARAMS, "Digital twin propertyBinding lack aspectId!");
        }

        AspectModel aspectModelInputParam = new AspectModel();
        aspectModelInputParam.setId(aspectId);

        AspectModel originAspectModel = aspectModelManager.getEntity(aspectModelInputParam);
        AspectModel preAspectModel = aspectModelManager.getPreEntity(aspectModelInputParam);

        aspectModelManager.replaceEntity(preAspectModel);
        aspectModelManager.cleanupEntity(originAspectModel);
    }

    @NotNull
    private String getUniquerId(String abilityCode, String processCode, String twinId) {
        return abilityCode + "_" + processCode + "_" + twinId;
    }

    private void buildDigitalTwin(String processCode, TwinningDefinition twinningDefinition, List<AspectDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        digitalTwin.setProcessCode(processCode);
        digitalTwinManager.initializeEntity(digitalTwin);
        digitalTwinManager.createEntity(digitalTwin);
        //TODO need add redis prefix, reset status, check hashKey type
        digitalTwin.startDigitalTwin();

        log.info("Build digital twin completed ! twinCode = [{}]", digitalTwin.getCode());
    }

    private void buildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            Map<String, Object> digitalSystemConnParam = systemDefinition.getDigitalSystemConnParam();

            Object id = digitalSystemConnParam.get("id");
            Object dbType = digitalSystemConnParam.get("dbType");
            Object connectionParams = digitalSystemConnParam.get("connectionParams");

            if (null == id || null == dbType || null == connectionParams) {
                log.error("Digital system definition Lack id or dbType or connectionParams !");

                throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                        String.format("Digital system definition lack necessary params! id = [%s] dbType = [%s] connectionParams = [%s]", id, dbType, connectionParams));
            }

            DigitalSystem inputParam = new NoahDigitalSystem();
            inputParam.setId(Convert.toStr(id));
            if (digitalSystemManager.hasEntity(inputParam)) {
                log.warn("DigitalSystemManager already had this digitalSystem, digital system id is [{}]", id);

                continue;
            }

            DigitalSystemDefinition digitalSystemDefinition = digitalSystemParser.get(Convert.toStr(dbType));
            //这里要每次生成新的DigitalSystemDefinition对象，否则后面会覆盖前面的数字系统连接
            DigitalSystemDefinition definition = new DigitalSystemDefinition();
            BeanUtil.copyProperties(digitalSystemDefinition, definition);

            definition.setDigitalSystemConnParam(systemDefinition.getDigitalSystemConnParam());
            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(definition);

            digitalSystemManager.initializeEntity(digitalSystem);
            digitalSystemManager.createEntity(digitalSystem);
        }
    }

    @Override
    public void destroyDigitalTwin(String processCode, String twinId, String abilityCode, String twinCode) throws Exception {
        IgniteCacheUtil.delSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, getUniquerId(abilityCode, processCode, twinId));

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setProcessCode(processCode);
        inputParam.setId(twinId);
        inputParam.setAbilityCode(abilityCode);
        inputParam.setCode(twinCode);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("DigitalTwin processCode [{}] twinCode [{}] no exist !", processCode, twinCode);

            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR, String.format("DigitalTwin processCode [%s] twinCode [%s] no exist!", processCode, twinCode));
        }

        digitalTwinManager.deleteEntity(digitalTwin);
        digitalTwinManager.cleanupEntity(digitalTwin);
    }

    @Override
    public void updateStatus(String processCode, String twinId, String abilityCode, String status, String twinCode) throws Exception {
        DigitalTwin digitalTwinInputParam = new DigitalTwin();
        digitalTwinInputParam.setProcessCode(processCode);
        digitalTwinInputParam.setId(twinId);
        digitalTwinInputParam.setAbilityCode(abilityCode);
        digitalTwinInputParam.setCode(twinCode);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(digitalTwinInputParam);

        if (null != digitalTwin) {
            digitalTwin.offLineDigitalTwin();
        } else {
            log.error("DigitalTwinService offLineDigitalTwin error, Digital Twin not exist! abilityCode = [{}}] processCode = [{}}] twinCode = [{}]", abilityCode, processCode, twinCode);

            throw StatusCodeException.error(StatusCode.E_NOT_FOUND,
                    String.format("DigitalTwinService offLineDigitalTwin error, digital Twin not exist! abilityCode = [%s] processCode = [%s] twinCode = [%s]", abilityCode, processCode, twinCode));
        }
    }

    @NotNull
    private String getTwinDefinitionRedisKey(Object abilityCode, String name) {
        return Constant.DEFINITION_CODE + abilityCode + ":" + name;
    }
}
