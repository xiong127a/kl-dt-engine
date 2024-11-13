package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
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
import com.zb.kl.kldtmetadata.types.MemberType;
import com.zb.kl.kldtppp.entity.dto.TwinEntityCreateDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityPropertyDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityRelaCreateDto;
import com.zb.kl.kldtppp.entity.dto.TwinEntityRelaPropDto;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.parser.managers.InternalDigitalSystemManager;
import com.zb.kl.kldtskeleton.skeleton.AspectModel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private YmlPropConfig ymlPropConfig;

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

            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
            if (null != digitalTwin) {

                if (digitalTwin instanceof RemoteDigitalTwin remoteDigitalTwin) {
//                    log.warn("The twin[twinCode={}] is created on node[ip={}].", twinCode, remoteDigitalTwin.getHostAddress());

                    throw CommonException.error(String.format("The twin[twinCode=%s] is created on node[ip=%s]. Addressing error", twinCode, remoteDigitalTwin.getHostAddress()));
                }

                log.warn("Digital twin [{}] had existed.", twinCode);

                return;
            }

            build(digitalTwinDefine, twinningDefinition);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void build(Map<String, Object> digitalTwinDefine, TwinningDefinition twinningDefinition) throws Exception {
        List<AspectDefinition> allAspectDefinitions = getAspectDefinitions(digitalTwinDefine);

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);
        digitalTwin.setAspectDefinitionMap(allAspectDefinitions);
        DigitalTwinManager.getInstance().initializeEntity(digitalTwin);
        DigitalTwinManager.getInstance().createEntity(digitalTwin);
        DigitalTwinManager.getInstance().startDigitalTwin(digitalTwin);

        createTwinTagDefinition(digitalTwin);
        createTwinRelationEdgeDefinition(digitalTwin);

        log.info("Build digital twin [{}] completed.", digitalTwin.getCode());
    }

    @Transactional(rollbackFor = Exception.class)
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

                List<AspectDefinition> allAspectDefinitions = getAspectDefinitions(digitalTwinDefine);

                preBuildDigitalTwin(twinningDefinition, allAspectDefinitions);
            } catch (Exception e) {
//                log.error("Pre build digital twin[twinCode={}] error", twinCode, e);

                throw CommonException.error(String.format("Pre build digital twin[twinCode=%s] error", twinCode), e);
            }
        }
    }

    @NotNull
    private List<AspectDefinition> getAspectDefinitions(Map<String, Object> digitalTwinDefine) {
        List<AspectDefinition> allAspectDefinitions = new ArrayList<>();

        Object aspectDefinitionObj = digitalTwinDefine.get("aspect");
        if (null != aspectDefinitionObj) {
            List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(aspectDefinitionObj, new TypeReference<>() {
            });
            allAspectDefinitions.addAll(aspectDefinitions);
        }

        Object dataSchemaDefinitionObj = digitalTwinDefine.get("dataSchema");
        if (null != dataSchemaDefinitionObj) {
            List<DataSchemaDefinition> dataSchemaDefinitions = objectMapper.convertValue(dataSchemaDefinitionObj, new TypeReference<>() {
            });

            for (DataSchemaDefinition dataSchemaDefinition : dataSchemaDefinitions) {
                allAspectDefinitions.add(BeanUtil.copyProperties(dataSchemaDefinition, AspectDefinition.class));
            }
        }
        return allAspectDefinitions;
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, List<AspectDefinition> aspectDefinitions) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().fromDocument(twinningDefinition);

        digitalTwin.setAspectDefinitionMap(aspectDefinitions);
        DigitalTwinManager.getInstance().preCreateEntity(digitalTwin);
    }

    @Override
    public void activeDigitalTwin(List<String> twinCodes) {
        for (String twinCode : twinCodes) {
            try {
                DigitalTwin originDigitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);

                DigitalTwin preDigitalTwin = DigitalTwinManager.getInstance().getPreEntity(twinCode);
                DigitalTwinManager.getInstance().initializeEntity(preDigitalTwin);
                DigitalTwinManager.getInstance().startDigitalTwin(preDigitalTwin);

                //TODO 1113 如果孪生体属性编码没有变化，则不处理图数据库tag表定义（之后可以根据属性编码更改tag表定义，可以不删除实体）
                try {
                    Set<String> originPropertiesSet = originDigitalTwin.getPropName2AspectCollection().keySet();
                    Set<String> prePropertiesSet = preDigitalTwin.getPropName2AspectCollection().keySet();
                    if (!originPropertiesSet.containsAll(prePropertiesSet)) {
                        graphOperationService.deleteTwinEntity(TwinEntityCreateDto.builder()
                                .abilityCode(ymlPropConfig.getNebulaAbilityCenterCode())
                                .twinCode(twinCode).build());

                        createTwinTagDefinition(preDigitalTwin);
                    }
                    createTwinRelationEdgeDefinition(preDigitalTwin);
                } catch (Exception nebula) {
                    log.error("Failed to create the graph database table definition.", nebula);
                }

                DigitalTwinManager.getInstance().cleanupEntity(originDigitalTwin);

                DigitalTwinManager.getInstance().replaceEntity(twinCode);
            } catch (Exception e) {
//                log.error("Digital twin[twinCode={}] active error.", twinCode, e);

                throw new RuntimeException(String.format("Digital twin[twinCode=%s] active error.", twinCode), e);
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

            String id = null != propertyBinding.getAspectId() ? propertyBinding.getAspectId() : propertyBinding.getDataSchemaId();
            AspectDefinition aspectDefinition = digitalTwin.getAspectDefinitionMap(id);
            List<PropertyDefinition> properties = aspectDefinition.getProperties();

            if (null != properties) {
                for (PropertyDefinition propertyDefinition : properties) {
                    propertyList.add(TwinEntityPropertyDto.builder()
                            .propertyCode(propertyBinding.getCode() + "·" + propertyDefinition.getCode())
                            .propertyName(propertyDefinition.getName()).build());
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
        DigitalTwinManager.getInstance().cleanupEntity(digitalTwin);

        graphOperationService.deleteTwinEntity(TwinEntityCreateDto.builder()
                .abilityCode(ymlPropConfig.getNebulaAbilityCenterCode())
                .twinCode(twinCode).build());
    }
}
