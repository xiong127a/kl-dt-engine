package com.zb.kl.busi.service.impl;

import com.zb.kl.busi.service.TwinEntityMixService;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtskeleton.entity.AssociationEntity;
import com.zb.kl.kldtskeleton.entity.EntityStartMix;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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

        DataSet primaryRelationDataSet = null;
        DataSet secondaryRelationDataSet = null;
        DataSet primaryAllValuesDataSet = null;
        DataSet secondarAllValuesDataSet = null;

        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .twinCode(primaryEntity.getTwinCode())
                    .entityCode(primaryEntityCode)
                    .entityDataId(primaryEntityCode)
                    .build());

            primaryRelationDataSet = primaryTwin.getRelationEntityCode(null);
            primaryAllValuesDataSet = primaryTwin.getAllValues();
        } catch (Exception e) {
            log.error("Execute the main entity to get the relationship, all values serve error.",e);

            throw CommonException.error("Execute the main entity to get the relationship, all values serve error.",e);
        } finally {
            ThreadLocalUtil.clear();
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .twinCode(secondaryEntity.getTwinCode())
                    .entityCode(secondaryEntityCode)
                    .entityDataId(secondaryEntityCode)
                    .build());

            secondaryRelationDataSet = secondaryTwin.getRelationEntityCode(null);
            secondarAllValuesDataSet = secondaryTwin.getAllValues();
        } catch (Exception e) {
            log.error("Execution sub-entity fetching relation, all values serve error.",e);

            throw CommonException.error("Execution sub-entity fetching relation, all values serve error.",e);
        } finally {
            ThreadLocalUtil.clear();
        }


        // 填充基本信息
        fillBaseInfo(entityStartMix, primaryEntity, secondaryEntity);

        // 填充关系信息
        if (null != primaryRelationDataSet && null != secondaryRelationDataSet){
            fillRelation(entityStartMix, primaryEntityCode,primaryRelationDataSet, secondaryRelationDataSet);
        }

        // 填充属性信息
        fillProperty(entityStartMix, primaryEntity, secondaryEntity);

        return entityStartMix;
    }

    private void fillProperty(EntityStartMix entityStartMix, DigitalTwinEntity primaryEntity, DigitalTwinEntity secondaryEntity) {

    }

    private void fillBaseInfo(EntityStartMix entityStartMix, DigitalTwinEntity primaryEntity, DigitalTwinEntity secondaryEntity) {

    }

    private void fillRelation(EntityStartMix entityStartMix, String primaryEntityCode, DataSet primaryRelationDataSet, DataSet secondaryRelationDataSet) throws Exception {
        EntityStartMix.RelationDTO relationDTO = new EntityStartMix.RelationDTO();
        entityStartMix.setRelation(relationDTO);
        relationDTO.setEntityCode(primaryEntityCode);

        // 如果主实体关联实体不为空，则将返回数据中children节点的数据填充好
        if (!primaryRelationDataSet.isEmpty()) {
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

                //TODO 处理关系
                IBasicType relationEntitiesBasicType = kvCollection.get("relationEntities");
                if (null != relationEntitiesBasicType) {

                    IBasicType<JSONObject,List<AssociationEntity.RelatedEntity>> arrayBasicType = DataType.convertToPrimitive(relationEntitiesBasicType.getValue(), DataType.ARRAY);
                    List<AssociationEntity.RelatedEntity> relatedEntities = arrayBasicType.getValue();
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
        }

        // 如果副实体没有关联实体，则直接返回
        if (secondaryRelationDataSet.isEmpty()) {
            return;
        }


    }
}
