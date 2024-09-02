package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.ArrangeDigitalTwinRelation;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtconnector.noah.model.FlightPathAspectModel;
import com.zb.kl.kldtmetadata.metadata.*;
import com.zb.kl.kldtppp.entity.dto.TwinEntityCreateDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityPropertyDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityRelaCreateDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityRelaPropDto;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.TwinRelationMapper;
import com.zb.kl.kldtskeleton.parser.managers.InternalDigitalSystemManager;
import com.zb.kl.kldtskeleton.skeleton.AspectModel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import lombok.extern.slf4j.Slf4j;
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
@Service
public class DigitalTwinServiceImpl implements DigitalTwinService {
    private final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private InternalDigitalSystemManager digitalSystemParser;

    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Resource
    private NebulaGraphOperationService graphOperationService;

    @Resource
    private TwinRelationMapper twinRelationMapper;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Response<Object> createDigitalTwin(String processCode, String twinId, String abilityCode) throws Exception {
        Object fullTwinDefinitionObj = igniteCacheAble.getString(twinId);

        if (null == fullTwinDefinitionObj) {
            log.error("Twin id [{}] definition cannot be blank", twinId);

            throw CommonException.error(String.format("Twin id [%s] definition cannot be blank", twinId));
        }

        Map<String, Object> digitalTwinDefine = objectMapper.readValue(Convert.toStr(fullTwinDefinitionObj), new TypeReference<>() {
        });

        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

        igniteCacheAble.addValue(DigitalTwin.getTwinDefinitionRedisKey(abilityCode, twinningDefinition.getCode()), objectMapper.writeValueAsString(twinningDefinition));

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(DigitalTwin.getAbilityTwinProcessCodes(abilityCode, twinningDefinition.getCode(), processCode));
        if (null != digitalTwin) {
            digitalTwin.onLineDigitalTwin();

            log.info("Digital twin enabled completed! Twin name = [{}]", digitalTwin.getCode());

            return Response.success(String.format("Digital twin enabled completed! Twin name = [%s]", digitalTwin.getCode()));
        }

        build(processCode, digitalTwinDefine, twinningDefinition);

        String abilityProcessTwinIdCodes = DigitalTwin.getAbilityTwinProcessCodes(abilityCode, twinningDefinition.getCode(), processCode);
        igniteCacheAble.addSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, abilityProcessTwinIdCodes);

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

            Object fullTwinDefinitionObj = igniteCacheAble.getString("update_" + twinId);

            if (null == fullTwinDefinitionObj) {
                log.error("Twin id [{}] definition cannot be blank", twinId);

                throw CommonException.error(String.format("Twin id [%s] definition cannot be blank", twinId));
            }

            Map<String, Object> digitalTwinDefine = objectMapper.readValue(Convert.toStr(fullTwinDefinitionObj), new TypeReference<>() {
            });

            TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

            List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<>() {
            });
            if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
                preBuildDigitalSystem(digitalSystemDefinitions);
            }

            List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<>() {
            });

            preBuildDigitalTwin(twinningDefinition, String.valueOf(processCode), aspectDefinitions);
        }
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, String processCode, List<AspectDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        digitalTwin.setProcessCode(processCode);
        DigitalTwinManager.getInstance().preCreateEntity(digitalTwin);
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

            //TODO Already init digital system need exclude

            DigitalSystemDefinition digitalSystemDefinition = digitalSystemParser.get(Convert.toStr(dbType));
            digitalSystemDefinition.setDigitalSystemConnParam(digitalSystemConnParam);
            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(digitalSystemDefinition);
            digitalSystem.setId(Convert.toStr(id));

            digitalSystemManager.preCreateEntity(digitalSystem);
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

            String abilityTwinProcessCodes = DigitalTwin.getAbilityTwinProcessCodes(Convert.toStr(abilityCode), Convert.toStr(twinCode), Convert.toStr(processCode));
            DigitalTwin preDigitalTwin = DigitalTwinManager.getInstance().getPreEntity(abilityTwinProcessCodes);
            TwinningDefinition twinningDefinition = preDigitalTwin.getTwinningDefinition();

            for (PropertyBindingDefinition propertyBinding : twinningDefinition.getPropertyBindings()) {
                //TODO Already active digital system need exclude
                activeDigitalSystem(propertyBinding);
            }

            DigitalTwin originDigitalTwin = DigitalTwinManager.getInstance().getEntity(abilityTwinProcessCodes);
            destroyKafkaConsume(originDigitalTwin);
            DigitalTwinManager.getInstance().cleanupEntity(originDigitalTwin);

            DigitalTwinManager.getInstance().initializeEntity(preDigitalTwin);
            //TODO digital twin state need handle again
            preDigitalTwin.startDigitalTwin();
            DigitalTwinManager.getInstance().replaceEntity(preDigitalTwin.getAbilityTwinProcessCodes());

            igniteCacheAble.addValue(DigitalTwin.getTwinDefinitionRedisKey(abilityCode, preDigitalTwin.getCode()), objectMapper.writeValueAsString(preDigitalTwin.getTwinningDefinition()));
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
            DigitalSystem preDigitalSystem = digitalSystemManager.getPreEntity(digitalSystemId);
            digitalSystemManager.initializeEntity(preDigitalSystem);
            digitalSystemManager.replaceEntity(digitalSystemId);

            DigitalSystem originDigitalSystem = digitalSystemManager.getEntity(digitalSystemId);
            digitalSystemManager.cleanupEntity(originDigitalSystem);
        }
    }

    private void buildDigitalTwin(String processCode, TwinningDefinition twinningDefinition, List<AspectDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        digitalTwin.setProcessCode(processCode);
        DigitalTwinManager.getInstance().initializeEntity(digitalTwin);
        DigitalTwinManager.getInstance().createEntity(digitalTwin);
        //TODO need add redis prefix, reset status, check hashKey type
        digitalTwin.startDigitalTwin();

        createTwinTagDefinition(twinningDefinition, aspectDefinitions, digitalTwin);

        createTwinRelationEdgeDefinition(digitalTwin);

        log.info("Build digital twin completed ! twinCode = [{}]", digitalTwin.getCode());
    }

    /**
     * Create twin relation edge definition
     * @param digitalTwin
     */
    private void createTwinRelationEdgeDefinition(DigitalTwin digitalTwin) {
        List<ArrangeDigitalTwinRelation> relationList = twinRelationMapper.getRelationList(digitalTwin.getId());
        if (CollUtil.isNotEmpty(relationList)) {

            for (ArrangeDigitalTwinRelation twinRelation : relationList) {
                TwinEntityRelaCreateDto entityRelaCreateDto = TwinEntityRelaCreateDto.builder()
                        .abilityCode(digitalTwin.getAbilityCode())
                        .twinCode(digitalTwin.getCode())
                        .twinRelationCode(twinRelation.getCode())
                        .relaPropList(Lists.newArrayList(TwinEntityRelaPropDto.builder()
                                .entityRelaPropCode("relationCode")
                                .entityRelaPropName("关联code")
                                .build())).build();

                graphOperationService.createTwinEntityRela(entityRelaCreateDto);
            }
        }
    }

    /**
     * Create twin tag definition
     * @param twinningDefinition
     * @param aspectDefinitions
     * @param digitalTwin
     */
    private void createTwinTagDefinition(TwinningDefinition twinningDefinition, List<AspectDefinition> aspectDefinitions, DigitalTwin digitalTwin) {
        List<TwinEntityPropertyDto> propertyList = Lists.newArrayList();
        List<PropertyBindingDefinition> propertyBindings = twinningDefinition.getPropertyBindings();
        if (CollUtil.isNotEmpty(propertyBindings)) {
            for (PropertyBindingDefinition propertyBinding : propertyBindings) {
                //Obtain twin property code
                String twinPropertyCode = twinningDefinition.getProperties().stream()
                        .filter(propertyDefinition -> propertyBinding.getId().equals(propertyDefinition.getId())).toList()
                        .get(0).getCode();

                //Obtain aspect definition
                List<AspectDefinition> specialAspectDefinitions = aspectDefinitions.stream()
                        .filter(definition -> propertyBinding.getAspectId().equals(definition.getId())).toList();

                //Obtain aspect properties
                List<PropertyDefinition> aspectProperties = specialAspectDefinitions.get(0).getProperties();
                for (PropertyDefinition aspectProperty : aspectProperties) {

                    propertyList.add(TwinEntityPropertyDto.builder()
                            .propertyCode(twinPropertyCode + "-" + aspectProperty.getCode())
                            .propertyName(aspectProperty.getName()).build());
                }
            }
        }

        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("code")
                .propertyName("编码").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("name")
                .propertyName("名称").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("description")
                .propertyName("描述").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("parentName")
                .propertyName("父孪生体code").build());
        graphOperationService.createTwinEntity(TwinEntityCreateDto.builder()
                .abilityCode(digitalTwin.getAbilityCode())
                .propertyList(propertyList)
                .twinCode(digitalTwin.getCode()).build());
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

            if (digitalSystemManager.hasEntity(Convert.toStr(id))) {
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
        String abilityTwinProcessCodes = DigitalTwin.getAbilityTwinProcessCodes(abilityCode, twinCode, processCode);

        igniteCacheAble.delSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, abilityTwinProcessCodes);

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(abilityTwinProcessCodes);

        if (null == digitalTwin) {
            log.error("DigitalTwin processCode [{}] twinCode [{}] no exist !", processCode, twinCode);

            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR, String.format("DigitalTwin processCode [%s] twinCode [%s] no exist!", processCode, twinCode));
        }

        DigitalTwinManager.getInstance().deleteEntity(digitalTwin);
        DigitalTwinManager.getInstance().cleanupEntity(digitalTwin);
    }

    @Override
    public void updateStatus(String processCode, String twinId, String abilityCode, String status, String twinCode) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(DigitalTwin.getAbilityTwinProcessCodes(abilityCode, twinCode, processCode));

        if (null != digitalTwin) {
            digitalTwin.offLineDigitalTwin();
        } else {
            log.error("DigitalTwinService offLineDigitalTwin error, Digital Twin not exist! abilityCode = [{}}] processCode = [{}}] twinCode = [{}]", abilityCode, processCode, twinCode);

            throw StatusCodeException.error(StatusCode.E_NOT_FOUND,
                    String.format("DigitalTwinService offLineDigitalTwin error, digital Twin not exist! abilityCode = [%s] processCode = [%s] twinCode = [%s]", abilityCode, processCode, twinCode));
        }
    }
}
