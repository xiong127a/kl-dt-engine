package com.zb.kl.busi.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.TwinEntityMixService;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.entity.EntityEndMix;
import com.zb.kl.entity.EntityStartMix;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.entity.DigitalTwinMixEntity;
import com.zb.kl.kldtcommons.entity.dto.EntityAlias;
import com.zb.kl.kldtmetadata.metadata.PropertyBindingDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.*;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.entity.AssociationEntity;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityRelationMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinMixEntityMapper;
import com.zb.kl.kldtskeleton.resource.entity.DigitalTwinEntityService;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.DigitalEntityReserver;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @date 2024/12/25 17:05
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Slf4j
@Service
public class TwinEntityMixServiceImpl implements TwinEntityMixService {

    private final DigitalTwinEntityMapper digitalTwinEntityMapper;

    private final DigitalTwinMixEntityMapper digitalTwinMixEntityMapper;

    private final TwinEntityService twinEntityService;

    private final DigitalTwinEntityRelationMapper relationMapper;

    private final ObjectMapper objectMapper;

    @Override
    public EntityStartMix buildWaitMixEntity(String primaryEntityCode, String secondaryEntityCode) throws Exception {
        EntityStartMix entityStartMix = new EntityStartMix();
        DigitalTwinEntity primaryEntity = digitalTwinEntityMapper.queryEntityByCode(primaryEntityCode);
        DigitalTwinEntity secondaryEntity = digitalTwinEntityMapper.queryEntityByCode(primaryEntityCode);
        if (null == primaryEntity || secondaryEntity == null) {
            log.error("The primary[primaryEntityCode={}] or secondary[secondaryEntityCode={}] entity does not exist.", primaryEntityCode, secondaryEntityCode);

            throw CommonException.error(String.format("The primary[primaryEntityCode=%s] or secondary[secondaryEntityCode=%s] entity does not exist.", primaryEntityCode, secondaryEntityCode));
        }

        DigitalTwin primaryTwin = DigitalTwinManager.getInstance().getEntity(primaryEntity.getTwinCode());
        DigitalTwin secondaryTwin = DigitalTwinManager.getInstance().getEntity(secondaryEntity.getTwinCode());
        if (null == primaryTwin || null == secondaryTwin) {
            log.error("The primary[primaryEntityCode={}] or secondary[secondaryEntityCode={}] twin does not exist.",
                    primaryEntity.getTwinCode(), secondaryEntity.getTwinCode());

            throw CommonException.error(String.format("The primary[primaryEntityCode=%s] or secondary[secondaryEntityCode=%s] twin does not exist.",
                    primaryEntity.getTwinCode(), secondaryEntity.getTwinCode()));
        }

        DataSet primaryRelationDataSet;
        DataSet secondaryRelationDataSet;
        DataSet primaryAllValuesDataSet;
        DataSet secondarAllValuesDataSet;
        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .abilityCode(primaryEntity.getAbilityCode())
                    .twinCode(primaryEntity.getTwinCode())
                    .entityCode(primaryEntityCode)
                    .entityDataId(primaryEntityCode)
                    .build());

            primaryRelationDataSet = (DataSet) primaryTwin.executeService("getRelationEntityCode", new KVCollection());
            primaryAllValuesDataSet = (DataSet) primaryTwin.executeService("getAllValues", new KVCollection());
        } catch (Exception e) {
            log.error("Execute the main entity to get the relationship, all values serve error.", e);

            throw CommonException.error("Execute the main entity to get the relationship, all values serve error.", e);
        } finally {
            ThreadLocalUtil.clear();
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .abilityCode(secondaryEntity.getAbilityCode())
                    .twinCode(secondaryEntity.getTwinCode())
                    .entityCode(secondaryEntityCode)
                    .entityDataId(secondaryEntityCode)
                    .build());

            secondaryRelationDataSet = (DataSet) secondaryTwin.executeService("getRelationEntityCode", new KVCollection());
            secondarAllValuesDataSet = (DataSet) secondaryTwin.executeService("getAllValues", new KVCollection());
        } catch (Exception e) {
            log.error("Execution sub-entity fetching relation, all values serve error.", e);

            throw CommonException.error("Execution sub-entity fetching relation, all values serve error.", e);
        } finally {
            ThreadLocalUtil.clear();
        }

        // 填充基本信息
        fillBaseInfo(entityStartMix, primaryEntity, secondaryEntity);

        // 填充关系信息
        if (null != primaryRelationDataSet) {
            fillRelation(entityStartMix, primaryEntityCode, primaryRelationDataSet, secondaryRelationDataSet, primaryTwin);
        }

        // 填充属性信息
        if (null != primaryAllValuesDataSet) {
            fillProperty(entityStartMix, primaryTwin, secondaryTwin, primaryAllValuesDataSet, secondarAllValuesDataSet);
        }

        return entityStartMix;
    }

    @Override
    public void mixEntity(EntityEndMix entityEndMix) throws Exception {
        // 生成新实体
        EntityEndMix.BaseInfoDTO baseInfo = entityEndMix.getBaseInfo();
        LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                .twinCode(baseInfo.getTwinCode())
                .abilityCode(baseInfo.getAbilityCode())
                .entityCode(baseInfo.getEntityCode())
                .entityDataId(baseInfo.getEntityCode()).build();

        try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
            DigitalTwinEntityService digitalTwinEntityService = (DigitalTwinEntityService) ResourceManager.getInstance().getEntity("DigitalTwinEntityService");

            DataSet addEntityDataSet = digitalTwinEntityService.addOrganizationEntity(baseInfo.getEntityName(), baseInfo.getEntityCode(),
                    baseInfo.getTwinCode(), baseInfo.getTwinName(), baseInfo.getOrganizationId(), baseInfo.getDescription(),
                    baseInfo.getAbilityCode(), baseInfo.getEntityType(), baseInfo.getRelationCode(), baseInfo.getRelationName(),
                    baseInfo.getPrimaryEntityCode(), baseInfo.getSecondaryEntityCode(),null,null);

            KVCollection firstRow = addEntityDataSet.getFirstRow();
            String entityId = firstRow.getStringValue("message");
            Boolean addEntityResult = (Boolean) firstRow.getValue("status");
            if (!addEntityResult) {
                // 实体code已存在
                throw CommonException.error("实体编码已存在,请重新输入实体编码.");
            }

            // 将被融合的两个实体 delete_flag 状态更新为1
            DigitalTwinEntity primaryTwinEntity = digitalTwinEntityMapper.queryEntityByCode(baseInfo.getPrimaryEntityCode());
            if (null != primaryTwinEntity) {
                updateEntityDeleteFlag(primaryTwinEntity);
            }

            DigitalTwinEntity secondaryTwinEntity = digitalTwinEntityMapper.queryEntityByCode(baseInfo.getSecondaryEntityCode());
            if (null != secondaryTwinEntity) {
                updateEntityDeleteFlag(secondaryTwinEntity);
            }

            // 保存别名
            EntityAlias entityAlias = new EntityAlias();
            entityAlias.setEntityId(entityId);
            entityAlias.setEntityCode(baseInfo.getEntityCode());
            entityAlias.setEntityName(baseInfo.getEntityName());
            entityAlias.setAlias(baseInfo.getAlias());

            twinEntityService.saveEntityAlias(entityAlias);

            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(baseInfo.getTwinCode());
            if (null == digitalTwin) {
                log.error("No twin instance[{}] was obtained.", baseInfo.getTwinCode());

                return;
            }

            // 新实体赋值
            KVCollection setPropKv = new KVCollection();

            List<EntityEndMix.PropInfoDTO> propInfos = entityEndMix.getPropInfo();
            if (null != propInfos && !propInfos.isEmpty()) {

                for (EntityEndMix.PropInfoDTO propInfo : propInfos) {

                    setPropKv.put("propertyName", new BasicString(propInfo.getPropertyName()));
                    setPropKv.put("aspectPropValues", new BasicJSON(JSONUtilities.readJSON(propInfo.getAspectPropValues())));

                    digitalTwin.executeService("setPropertyValues", setPropKv);
                }
            }

            // 新实体绑定关系
            KVCollection setRelationKv = new KVCollection();

            List<EntityEndMix.RelationDTO> relation = entityEndMix.getRelation();
            if (null != relation && !relation.isEmpty()) {

                for (EntityEndMix.RelationDTO relationDTO : relation) {

                    List<String> relationEntityCodes = relationDTO.getRelationEntityCode();
                    if (null != relationEntityCodes && !relationEntityCodes.isEmpty()) {

                        for (String relationEntityCode : relationEntityCodes) {
                            setRelationKv.put("relationCode", new BasicString(relationDTO.getRelationCode()));
                            setRelationKv.put("relationEntityCode", new BasicString(relationEntityCode));

                            digitalTwin.executeService("setRelationEntityCode", setRelationKv);
                        }
                    }
                }
            }
        }
    }

    private void updateEntityDeleteFlag(DigitalTwinEntity twinEntity) {
        twinEntity.setDeleteFlag(1);
        digitalTwinEntityMapper.update(twinEntity);

        DigitalTwinEntityRelation entityRelation = relationMapper.getEntityRelation(twinEntity.getEntityCode(), twinEntity.getAbilityCode(), twinEntity.getOrganizationId());
        if (null == entityRelation){
            return;
        }

        entityRelation.setDeleteFlag(1);
        relationMapper.update(entityRelation);
    }

    @Override
    public boolean verifyEntityCode(String entityCode) {
        return digitalTwinEntityMapper.countByCode(entityCode) != 0;
    }

    @Override
    public void splitEntity(String entityId) {
        DigitalTwinMixEntity mixEntity = digitalTwinMixEntityMapper.getById(entityId);
        if (null == mixEntity) {
            log.error("Entity not found or the entity is not a fused entity.");

            throw CommonException.error("Entity not found or the entity is not a fused entity.");
        }

        twinEntityService.updateDeleteFlag(entityId);

        // 恢复被融合的两个实体
        DigitalTwinEntity primaryTwinEntity = digitalTwinEntityMapper.queryEntityByCode(mixEntity.getPrimaryEntityCode());
        primaryTwinEntity.setDeleteFlag(0);
        digitalTwinEntityMapper.update(primaryTwinEntity);

        DigitalTwinEntityRelation primaryEntityRelation = relationMapper.getEntityRelation(primaryTwinEntity.getEntityCode(), primaryTwinEntity.getAbilityCode(), primaryTwinEntity.getOrganizationId());
        primaryEntityRelation.setDeleteFlag(0);
        relationMapper.update(primaryEntityRelation);

        DigitalTwinEntity secondaryTwinEntity = digitalTwinEntityMapper.queryEntityByCode(mixEntity.getSecondaryEntityCode());
        secondaryTwinEntity.setDeleteFlag(0);
        digitalTwinEntityMapper.update(secondaryTwinEntity);

        DigitalTwinEntityRelation secondaryEntityRelation = relationMapper.getEntityRelation(secondaryTwinEntity.getEntityCode(), secondaryTwinEntity.getAbilityCode(), secondaryTwinEntity.getOrganizationId());
        secondaryEntityRelation.setDeleteFlag(0);
        relationMapper.update(secondaryEntityRelation);
    }

    private void fillProperty(EntityStartMix entityStartMix, DigitalTwin primaryTwin, DigitalTwin secondaryTwin, DataSet primaryAllValuesDataSet, DataSet secondarAllValuesDataSet) {
        // 筛选出副实体上与主实体一样的属性面
        Map<String, PropertyBindingDefinition> propertyBindingDefinitionMap = primaryTwin.getPropertyBindingDefinitionMap();
        for (PropertyBindingDefinition definition : propertyBindingDefinitionMap.values()) {

            //根据 aspect、digitalSystemID、dataSchemaId 类型分别进行比较
            String aspectId = definition.getAspectId();
            String digitalSystemID = definition.getDigitalSystemID();
            String dataSchemaId = definition.getDataSchemaId();
            Optional<PropertyBindingDefinition> any = Optional.empty();
            if (null != aspectId && !aspectId.isEmpty()) {
                any = secondaryTwin.getPropertyBindingDefinitionMap().values().stream()
                        .filter(bindingDefinition -> aspectId.equals(bindingDefinition.getAspectId()))
                        .findAny();
            } else if (null != digitalSystemID && !digitalSystemID.isEmpty()) {
                any = secondaryTwin.getPropertyBindingDefinitionMap().values().stream()
                        .filter(bindingDefinition -> digitalSystemID.equals(bindingDefinition.getDigitalSystemID()))
                        .findAny();
            } else if (null != dataSchemaId && !dataSchemaId.isEmpty()) {
                any = secondaryTwin.getPropertyBindingDefinitionMap().values().stream()
                        .filter(bindingDefinition -> dataSchemaId.equals(bindingDefinition.getDataSchemaId()))
                        .findAny();
            }

            if (any.isPresent()) {
                PropertyBindingDefinition secondaryDefinition = any.get();
                KVCollection firstRow = secondarAllValuesDataSet.getFirstRow();
                if (null == firstRow || firstRow.isEmpty()) {
                    continue;
                }

                BasicDataSet basicDataSet = (BasicDataSet) firstRow.get(secondaryDefinition.getCode());
                DataSet dataSet = basicDataSet.getValue();
                if (dataSet.getFirstRow().isEmpty()) {
                    continue;
                }
                BasicDataSet aspectBasicDataSet = (BasicDataSet) primaryAllValuesDataSet.getFirstRow().get(secondaryDefinition.getCode());
                DataSet aspectDataSet = aspectBasicDataSet.getValue();
                aspectDataSet.addRow(dataSet.getFirstRow());
            }
        }

        try {
            entityStartMix.setPropInfo(primaryAllValuesDataSet.toJSON().toMap());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    private void fillBaseInfo(EntityStartMix entityStartMix, DigitalTwinEntity primaryEntity, DigitalTwinEntity secondaryEntity) {
        DigitalTwinEntity primaryTwinEntity = twinEntityService.entityDetailsById(primaryEntity.getId());
        DigitalTwinEntity secondaryTwinEntity = twinEntityService.entityDetailsById(secondaryEntity.getId());

        EntityStartMix.BaseInfoDTO baseInfoDTO = EntityStartMix.BaseInfoDTO.builder()
                .twinCode(primaryTwinEntity.getTwinCode())
                .twinName(primaryTwinEntity.getTwinName())
                .abilityCode(primaryTwinEntity.getAbilityCode())
                .icon(EntityStartMix.BaseInfoDTO.IconDTO.builder().master(primaryTwinEntity.getImageUrl())
                        .deputy(secondaryTwinEntity.getImageUrl()).build())
                .entityCode(EntityStartMix.BaseInfoDTO.EntityCodeDTO.builder().master(primaryTwinEntity.getEntityName())
                        .deputy(secondaryTwinEntity.getEntityCode()).build())
                .entityName(EntityStartMix.BaseInfoDTO.EntityNameDTO.builder().master(primaryTwinEntity.getEntityName())
                        .deputy(secondaryEntity.getEntityName()).build())
                .organizationId(EntityStartMix.BaseInfoDTO.OrganizationIdDTO.builder().master(primaryTwinEntity.getOrganizationId())
                        .deputy(secondaryTwinEntity.getOrganizationId()).build())
                .organizationCode(EntityStartMix.BaseInfoDTO.OrganizationCodeDTO.builder().master(primaryTwinEntity.getOrganizationCode())
                        .deputy(secondaryTwinEntity.getOrganizationCode()).build())
                .organizationName(EntityStartMix.BaseInfoDTO.OrganizationNameDTO.builder().master(primaryTwinEntity.getOrganizationName())
                        .deputy(secondaryTwinEntity.getOrganizationName()).build())
                .description(EntityStartMix.BaseInfoDTO.DescriptionDTO.builder().master(primaryTwinEntity.getDescription())
                        .deputy(secondaryTwinEntity.getDescription()).build())
                .aliasList(EntityStartMix.BaseInfoDTO.AliasListDTO.builder().master(primaryTwinEntity.getAliasList())
                        .deputy(secondaryTwinEntity.getAliasList()).build()).build();

        entityStartMix.setBaseInfo(baseInfoDTO);
    }

    private void fillRelation(EntityStartMix entityStartMix, String primaryEntityCode, DataSet primaryRelationDataSet, DataSet secondaryRelationDataSet, DigitalTwin primaryTwin) throws Exception {
        EntityStartMix.RelationDTO relationDTO = new EntityStartMix.RelationDTO();
        entityStartMix.setRelation(relationDTO);
        relationDTO.setEntityCode(primaryEntityCode);

        // 如果主实体关联实体不为空，则将返回数据中children节点的数据填充好
        if (!primaryRelationDataSet.getData().isEmpty()) {
            List<EntityStartMix.RelationDTO.ChildrenDTO> childrenDTOS = new ArrayList<>();
            relationDTO.setChildren(childrenDTOS);

            KVCollectionList kvCollections = primaryRelationDataSet.getData();
            for (KVCollection kvCollection : kvCollections) {
                EntityStartMix.RelationDTO.ChildrenDTO.SourceDTO sourceDTO = new EntityStartMix.RelationDTO.ChildrenDTO.SourceDTO();
                sourceDTO.setEntityCode(kvCollection.getStringValue("entityCode")); // 主实体code
                sourceDTO.setEntityName(kvCollection.getStringValue("entityName")); // 主实体名称

                EntityStartMix.RelationDTO.ChildrenDTO.ChildrenDTOBuilder childrenDTOBuilder = EntityStartMix.RelationDTO.ChildrenDTO.builder()
                        .relationCode(kvCollection.getStringValue("relationCode")) // relationCode 关系code
                        .relationType(kvCollection.getStringValue("linkType")) // linkType 关系链接类型
                        .relationName(kvCollection.getStringValue("relationName"));// relationName 关系名称

                IBasicType iBasicType = kvCollection.get("relationEntities");
                List<AssociationEntity.RelatedEntity> relatedEntities = null;
                // 远程调用时，经过了序列化
                if (iBasicType instanceof BasicString) {
                    BasicString relationEntitiesBasicType = (BasicString) iBasicType;
                    relatedEntities = objectMapper.readValue(relationEntitiesBasicType.getValue(), new TypeReference<>() {
                    });
                    // 本地调用时，未经过序列化
                } else if (iBasicType instanceof BasicArray<?>) {
                    BasicArray<AssociationEntity.RelatedEntity> relationEntitiesBasicType = (BasicArray) iBasicType;
                    relatedEntities = relationEntitiesBasicType.getValue();
                }

                if (null == relatedEntities) {
                    return;
                }
                for (AssociationEntity.RelatedEntity relatedEntity : relatedEntities) {

                    EntityStartMix.RelationDTO.ChildrenDTO childrenDTO = childrenDTOBuilder.entityId(relatedEntity.getRelationEntityId()) // entityId 关联实体id
                            .entityCode(relatedEntity.getRelationEntityCode()) // entityCode 关联实体code
                            .entityName(relatedEntity.getRelationEntityName()) // entityName 关联实体名称
                            .relationTwinId(relatedEntity.getRelationTwinId()) // relationTwinId 关联孪生体id
                            .source(sourceDTO).build();

                    childrenDTOS.add(childrenDTO);
                }
            }
        }

        // 如果副实体没有关联实体，则直接返回
        if (null == secondaryRelationDataSet || secondaryRelationDataSet.getData().isEmpty()) {
            return;
        }

        for (KVCollection kvCollection : secondaryRelationDataSet.getData()) {

            // 查看该关系所属孪生体是否在主实体所属孪生体的血缘链上
            String twinCode = kvCollection.getStringValue("twinCode");
            if (!primaryTwin.getTwinningDefinition().getEntityReferences().getLineages().contains(twinCode)) {
                continue;
            }

            if (null == relationDTO.getChildren()) {
                List<EntityStartMix.RelationDTO.ChildrenDTO> childrenDTOS = new ArrayList<>();
                relationDTO.setChildren(childrenDTOS);
            }

            EntityStartMix.RelationDTO.ChildrenDTO.SourceDTO sourceDTO = new EntityStartMix.RelationDTO.ChildrenDTO.SourceDTO();
            sourceDTO.setEntityCode(kvCollection.getStringValue("entityCode")); // 主实体code
            sourceDTO.setEntityName(kvCollection.getStringValue("entityName")); // 主实体名称

            EntityStartMix.RelationDTO.ChildrenDTO.ChildrenDTOBuilder childrenDTOBuilder = EntityStartMix.RelationDTO.ChildrenDTO.builder()
                    .relationCode(kvCollection.getStringValue("relationCode")) // relationCode 关系code
                    .relationType(kvCollection.getStringValue("linkType")) // linkType 关系链接类型
                    .relationName(kvCollection.getStringValue("relationName"));// relationName 关系名称

            IBasicType iBasicType = kvCollection.get("relationEntities");
            List<AssociationEntity.RelatedEntity> relatedEntities = null;
            if (iBasicType instanceof BasicString) {
                BasicString relationEntitiesBasicType = (BasicString) iBasicType;
                relatedEntities = objectMapper.readValue(relationEntitiesBasicType.getValue(), new TypeReference<>() {
                });
            } else if (iBasicType instanceof BasicArray<?>) {
                BasicArray<AssociationEntity.RelatedEntity> relationEntitiesBasicType = (BasicArray) iBasicType;
                relatedEntities = relationEntitiesBasicType.getValue();
            }

            if (null == relatedEntities) {
                return;
            }
            for (AssociationEntity.RelatedEntity relatedEntity : relatedEntities) {

                EntityStartMix.RelationDTO.ChildrenDTO childrenDTO = childrenDTOBuilder.entityId(relatedEntity.getRelationEntityId()) // entityId 关联实体id
                        .entityCode(relatedEntity.getRelationEntityCode()) // entityCode 关联实体code
                        .entityName(relatedEntity.getRelationEntityName()) // entityName 关联实体名称
                        .relationTwinId(relatedEntity.getRelationTwinId()) // relationTwinId 关联孪生体id
                        .source(sourceDTO).build();

                relationDTO.getChildren().add(childrenDTO);
            }
        }
    }
}
