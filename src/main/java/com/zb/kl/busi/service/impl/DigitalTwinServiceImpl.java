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
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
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
    public Response<Object> createDigitalTwin(String twinCode) throws Exception {
        Object fullTwinDefinitionObj = igniteCacheAble.getString(twinCode);

        if (null == fullTwinDefinitionObj) {
            log.error("Twin Code [{}] definition cannot be blank", twinCode);

            throw CommonException.error(String.format("Twin Code [%s] definition cannot be blank", twinCode));
        }

        Map<String, Object> digitalTwinDefine = objectMapper.readValue(Convert.toStr(fullTwinDefinitionObj), new TypeReference<>() {
        });

        TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

        igniteCacheAble.addValue(DigitalTwin.getTwinDefinitionRedisKey(twinCode), objectMapper.writeValueAsString(twinningDefinition));

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null != digitalTwin && !(digitalTwin instanceof RemoteDigitalTwin)) {
            log.info("Digital twin [{}] had existed.", twinCode);

            return Response.success(String.format("Digital twin [%s] had existed.", twinCode));
        }

        build(digitalTwinDefine, twinningDefinition);
        igniteCacheAble.addSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, twinCode);

        return Response.success(String.format("Build digital twin [%s] completed.", twinCode));
    }

    private void build(Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) throws Exception {
        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<>() {
        });

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);
        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        DigitalTwinManager.getInstance().initializeEntity(digitalTwin);
        DigitalTwinManager.getInstance().createEntity(digitalTwin);
        digitalTwin.startDigitalTwin();

//        createTwinTagDefinition(twinningDefinition, aspectDefinitions, digitalTwin);
//        createTwinRelationEdgeDefinition(digitalTwin);

        log.info("Build digital twin [{}] completed.", digitalTwin.getCode());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void preCreateDigitalTwin(List<String> twinCodes) throws Exception {
        for (String twinCode : twinCodes) {
            Object fullTwinDefinitionObj = igniteCacheAble.getString(twinCode);

            if (null == fullTwinDefinitionObj) {
                log.error("Twin code [{}] definition cannot be blank.", twinCode);

                throw CommonException.error(String.format("Twin code [%s] definition cannot be blank.", twinCode));
            }

            Map<String, Object> digitalTwinDefine = objectMapper.readValue(Convert.toStr(fullTwinDefinitionObj), new TypeReference<>() {
            });

            TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

            List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<>() {
            });

            preBuildDigitalTwin(twinningDefinition, aspectDefinitions);
        }
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, List<AspectDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        DigitalTwinManager.getInstance().preCreateEntity(digitalTwin);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void activeDigitalTwin(List<String> twinCodes) throws Exception {
        for (String twinCode : twinCodes) {
            DigitalTwin preDigitalTwin = DigitalTwinManager.getInstance().getPreEntity(twinCode);

            DigitalTwin originDigitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
            DigitalTwinManager.getInstance().cleanupEntity(originDigitalTwin);

            DigitalTwinManager.getInstance().initializeEntity(preDigitalTwin);
            preDigitalTwin.startDigitalTwin();
            DigitalTwinManager.getInstance().replaceEntity(twinCode);

            igniteCacheAble.addValue(DigitalTwin.getTwinDefinitionRedisKey(twinCode), objectMapper.writeValueAsString(preDigitalTwin.getTwinningDefinition()));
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

            if (DigitalSystemManager.getInstance().hasEntity(Convert.toStr(id))) {
                log.warn("DigitalSystemManager already had this digitalSystem, digital system id is [{}]", id);

                continue;
            }

            DigitalSystemDefinition digitalSystemDefinition = digitalSystemParser.get(Convert.toStr(dbType));
            //这里要每次生成新的DigitalSystemDefinition对象，否则后面会覆盖前面的数字系统连接
            DigitalSystemDefinition definition = new DigitalSystemDefinition();
            BeanUtil.copyProperties(digitalSystemDefinition, definition);

            definition.setDigitalSystemConnParam(systemDefinition.getDigitalSystemConnParam());
            DigitalSystem digitalSystem = DigitalSystemManager.getInstance().fromDocument(definition);

            DigitalSystemManager.getInstance().initializeEntity(digitalSystem);
            DigitalSystemManager.getInstance().createEntity(digitalSystem);
        }
    }

    @Override
    public void destroyDigitalTwin(String twinCode) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("Digital twin [twinCode={}] no exist.", twinCode);

            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                    String.format("Digital twin [twinCode=%s] no exist.", twinCode));
        }

        DigitalTwinManager.getInstance().deleteEntity(twinCode);
        DigitalTwinManager.getInstance().cleanupEntity(digitalTwin);
        igniteCacheAble.delSetValue(Constant.DIGITAL_TWIN_CREATED_CODE, twinCode);
    }
}
