package com.zb.kl.busi.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtconnector.noah.model.FlightPathAspectModel;
import com.zb.kl.kldtmetadata.metadata.*;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.MemberType;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityCreateDto;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityPropertyDto;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityRelaCreateDto;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityRelaPropDto;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.AspectModel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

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
    private IgniteCacheAble igniteCacheAble;

    @Resource
    private NebulaGraphOperationService graphOperationService;

    @Resource
    private YmlPropConfig ymlPropConfig;

    @Value("${agent.toolAgentsCode}")
    private List<String> toolAgentsCodes;

    @Value("${ontology.code}")
    private List<String> ontologyCodes;

    @Override
    public void createDigitalTwin(String twinCode) throws Exception {
        String fullTwinDefinition = igniteCacheAble.getString(twinCode);

        if (null == fullTwinDefinition) {
            log.error("Twin Code [{}] definition cannot be blank", twinCode);

            throw CommonException.error(String.format("Twin Code [%s] definition cannot be blank", twinCode));
        }

        try {
            Map<String, Object> digitalTwinDefine = objectMapper.readValue(fullTwinDefinition, new TypeReference<>() {
            });

            TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);
            //创建或更新图Tag表
            createOrUpdateNebulaTag(digitalTwinDefine, twinningDefinition);

            if (!"edge".equals(ymlPropConfig.getIgniteExecuteModel())) {
                DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
                if (null != digitalTwin) {

                    if (digitalTwin instanceof RemoteDigitalTwin remoteDigitalTwin) {
                        throw CommonException.error(String.format("孪生体[twinCode=%s]已经在节点[ip=%s]上初始化完成，不应该再去其他节点初始化。", twinCode, remoteDigitalTwin.getHostAddress()));
                    }

                    log.warn("孪生体[twinCode={}]已经存在。", twinCode);

                    return;
                }
            }

            build(digitalTwinDefine, twinningDefinition);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void build(Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) throws Exception {
        List<BaseModelDefinition> allAspectDefinitions = getAspectDefinitions(digitalTwinDefine);
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);
        digitalTwin.setAspectDefinitionMap(allAspectDefinitions);
        DigitalTwinManager.getInstance().initializeEntity(digitalTwin);
        DigitalTwinManager.getInstance().createEntity(digitalTwin);
        DigitalTwinManager.getInstance().startDigitalTwin(digitalTwin);

        log.info("Build digital twin [{}] completed.", digitalTwin.getCode());
    }

    /**
     * 创建或更新图Tag表
     * @param digitalTwinDefine
     * @param twinningDefinition
     * @throws Exception
     */
    private void createOrUpdateNebulaTag(Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) throws Exception {
        try {
            if (ymlPropConfig.getNebulaEnabled()) {
                List<BaseModelDefinition> allAspectDefinitions = getAspectDefinitions(digitalTwinDefine);
                DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);
                digitalTwin.setAspectDefinitionMap(allAspectDefinitions);

                createTwinTagDefinition(digitalTwin);
                createTwinRelationEdgeDefinition(digitalTwin);

                log.info("创建或更新图Tag表完毕,表：twin_entity_{}", digitalTwin.getCode());
            }
        } catch (Exception e) {
            log.error("创建或更新图Tag表异常,e={}", e);
        }
    }

    @Override
    public void preCreateDigitalTwin(List<String> twinCodes) {
        for (String twinCode : twinCodes) {
            String fullTwinDefinitionObj = igniteCacheAble.getString(twinCode);

            if (null == fullTwinDefinitionObj) {
                log.error("Twin code [{}] definition cannot be blank.", twinCode);

                throw CommonException.error(String.format("Twin code [%s] definition cannot be blank.", twinCode));
            }

            try {
                Map<String, Object> digitalTwinDefine = objectMapper.readValue(fullTwinDefinitionObj, new TypeReference<>() {
                });

                TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);

                List<BaseModelDefinition> allAspectDefinitions = getAspectDefinitions(digitalTwinDefine);

                preBuildDigitalTwin(twinningDefinition, allAspectDefinitions);
            } catch (Exception e) {
                throw CommonException.error(String.format("Pre build digital twin[twinCode=%s] error", twinCode), e);
            }
        }
    }

    @NotNull
    private List<BaseModelDefinition> getAspectDefinitions(Map<String, Object> digitalTwinDefine) {
        List<BaseModelDefinition> allAspectDefinitions = new ArrayList<>();

        addModelDefinition(allAspectDefinitions, digitalTwinDefine.get("aspect"));
        addModelDefinition(allAspectDefinitions, digitalTwinDefine.get("dataSchema"));
        addModelDefinition(allAspectDefinitions, digitalTwinDefine.get("dataTable"));
        return allAspectDefinitions;
    }

    public void addModelDefinition(List<BaseModelDefinition> allAspectDefinitions, Object aspectDefinitionObj) {
        if (null != aspectDefinitionObj) {
            List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(aspectDefinitionObj, new TypeReference<>() {
            });
            allAspectDefinitions.addAll(aspectDefinitions);
        }
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, List<BaseModelDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        DigitalTwinManager.getInstance().preCreateEntity(digitalTwin);
    }

    @Override
    public void activeDigitalTwin(List<String> twinCodes) {
        for (String twinCode : twinCodes) {
            try {
                DigitalTwin originDigitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
                Set<String> originPropertiesSet = originDigitalTwin.getPropName2AspectCollection().keySet();
                List<String> originRelationCodes = originDigitalTwin.getTwinningDefinition().getEntityReferences().getReferences().stream()
                        .filter(relationshipDefinition -> MemberType.Relation == relationshipDefinition.getMemberType())
                        .map(RelationshipDefinition::getCode)
                        .toList();

                DigitalTwin preDigitalTwin = DigitalTwinManager.getInstance().getPreEntity(twinCode);
                DigitalTwinManager.getInstance().initializeEntity(preDigitalTwin);
                DigitalTwinManager.getInstance().startDigitalTwin(preDigitalTwin);

                if (ymlPropConfig.getNebulaEnabled()) {
                    try {
                        Set<String> prePropertiesSet = preDigitalTwin.getPropName2AspectCollection().keySet();
                        //注释掉下面，不能直接删tag，有历史数据会导致数据丢失,直接在本体定义里手动添加属性即可
                        // 如果更新前实体表定义字段不包括现在实体表定义字段，则新建实体表定义
                        /*if (!originPropertiesSet.containsAll(prePropertiesSet)) {
                            // 先删除原来创建的实体定义表
                            graphOperationService.dropTwinEntity(TwinEntityCreateDto.builder()
                                    .abilityCode(ymlPropConfig.getNebulaAbilityCenterCode())
                                    .twinCode(twinCode).build());

                            // 新建实体定义表
                            createTwinTagDefinition(preDigitalTwin);
                        }*/

                        List<String> relationCodes = preDigitalTwin.getTwinningDefinition().getEntityReferences().getReferences().stream()
                                .filter(relationshipDefinition -> MemberType.Relation == relationshipDefinition.getMemberType())
                                .map(RelationshipDefinition::getCode)
                                .toList();
                        // 如果更新前关系编码不包括现在关系编码，则新建关系表定义
                        if (!new HashSet<>(originRelationCodes).containsAll(relationCodes)) {
                            createTwinRelationEdgeDefinition(preDigitalTwin);
                        }
                    } catch (Exception nebula) {
                        log.error("Failed to create the graph database table definition.", nebula);
                    }
                }

                DigitalTwinManager.getInstance().replaceEntity(twinCode);

                DigitalTwinManager.getInstance().cleanupEntity(originDigitalTwin);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    public void rollbackDigitalTwin(List<String> twinCodes) throws Exception {
        for (String twinCode : twinCodes) {
            createDigitalTwin(twinCode);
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
        List<RelationshipDefinition> relationList = digitalTwin.getTwinningDefinition().getEntityReferences().getReferences().stream()
                .filter(relationshipDefinition -> MemberType.Relation == relationshipDefinition.getMemberType())
                .toList();

        TwinEntityRelaCreateDto entityRelaCreateDto;
        for (RelationshipDefinition relationshipDefinition : relationList) {
            entityRelaCreateDto = TwinEntityRelaCreateDto.builder()
                    .twinCode(digitalTwin.getCode())
                    .twinRelationCode(relationshipDefinition.getCode())
                    .relaPropList(Lists.newArrayList(TwinEntityRelaPropDto.builder()
                                    .entityRelaPropCode("relationCode")
                                    .entityRelaPropName("关联code")
                                    .build(),
                            TwinEntityRelaPropDto.builder()
                                    .entityRelaPropCode("linkType")
                                    .entityRelaPropName("关联类型")
                                    .build())).build();

            graphOperationService.createTwinEntityRela(entityRelaCreateDto);
        }

    }

    /**
     * Create twin tag definition
     * @param digitalTwin
     */
    private void createTwinTagDefinition(DigitalTwin digitalTwin) {
        List<TwinEntityPropertyDto> propertyList = Lists.newArrayList();
        TwinningDefinition twinningDefinition = digitalTwin.getTwinningDefinition();
        List<PropertyBindingDefinition> propertyBindings = twinningDefinition.getPropertyBindings();

        for (PropertyBindingDefinition propertyBinding : propertyBindings) {

            String id = null;
            if (propertyBinding.getAspectId() != null) {
                id = propertyBinding.getAspectId();
            } else if (propertyBinding.getDataSchemaId() != null) {
                id = propertyBinding.getDataSchemaId();
            } else if (propertyBinding.getDataTableId() != null) {
                id = propertyBinding.getDataTableId();
            }

            BaseModelDefinition aspectDefinition = digitalTwin.getAspectDefinitionMap(id);
            List<PropertyDefinition> properties = aspectDefinition.getProperties();

            if (null != properties) {
                for (PropertyDefinition propertyDefinition : properties) {
                    String dataType = propertyDefinition.getDataType();
                    //转换成图数据库数据类型
                    String nebulaDataType = DataType.toNebulaDataType(dataType);

                    propertyList.add(TwinEntityPropertyDto.builder()
                            .propertyCode(propertyBinding.getCode() + "·" + propertyDefinition.getCode())
                            .propertyDataType(nebulaDataType)
                            .propertyName(propertyDefinition.getName())
                            //.defaultValue(propertyDefinition.getDefaultValue() != null ? propertyDefinition.getDefaultValue().getStringValue() : "")
                            .build());
                }
            }
        }

        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("code")
                .propertyDataType("string")
                .propertyName("编码").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("name")
                .propertyDataType("string")
                .propertyName("名称").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("description")
                .propertyDataType("string")
                .propertyName("描述").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("parentName")
                .propertyDataType("string")
                .propertyName("父孪生体code").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("lineage")
                .propertyDataType("string")
                .propertyName("血缘链").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("organizationTree")
                .propertyDataType("string")
                .propertyName("组织树").build());
        propertyList.add(TwinEntityPropertyDto.builder()
                .propertyCode("alias")
                .propertyDataType("string")
                .propertyName("别名").build());

        //创建或更新TAG表
        graphOperationService.createOrUpdateTagDefinition(TwinEntityCreateDto.builder()
                .propertyList(propertyList)
                .twinCode(digitalTwin.getCode()).build());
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
        DigitalTwinManager.getInstance().stopDigitalTwin(digitalTwin);
        DigitalTwinManager.getInstance().cleanupEntity(digitalTwin);

        //注释掉下面，不能直接删tag，有历史数据会导致数据丢失
        /*if (ymlPropConfig.getNebulaEnabled()) {
            graphOperationService.dropTwinEntity(TwinEntityCreateDto.builder()
                    .abilityCode(ymlPropConfig.getNebulaAbilityCenterCode())
                    .twinCode(twinCode).build());
        }*/
    }
}
