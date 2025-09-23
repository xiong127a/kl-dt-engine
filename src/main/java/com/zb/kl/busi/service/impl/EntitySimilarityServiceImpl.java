package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.PageUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zb.kl.busi.service.EntitySimilarityService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityAlignment;
import com.zb.kl.kldtcommons.entity.dto.EntityAlignmentDetails;
import com.zb.kl.kldtcommons.entity.dto.EntityAlignmentDto;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityAlignmentMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwinProperty;
import com.zb.kl.kldtskeleton.utils.DigitalEntityReserver;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: wyt
 * @CreateTime: 2025-09-22  16:45
 * @Description: TODO
 */
@Slf4j
@Service
@AllArgsConstructor
public class EntitySimilarityServiceImpl extends ServiceImpl<DigitalTwinEntityAlignmentMapper, DigitalTwinEntityAlignment> implements EntitySimilarityService {

    private final DigitalTwinEntityMapper entityMapper;

    @Override
    public PageInfo<EntityAlignmentDto> similarityPage(String entityName, Long pageNo, Long pageSize) {
        List<DigitalTwinEntityAlignment> alignmentList = this.getBaseMapper().similarityPage(entityName, pageNo, pageSize);
        if(alignmentList.isEmpty()){
            return new PageInfo<>();
        }
        List<EntityAlignmentDto> dtoList = new ArrayList<>();
        for(DigitalTwinEntityAlignment alignment : alignmentList){
            EntityAlignmentDto dto = new EntityAlignmentDto();
            dto.setId(alignment.getId());
            dto.setEntityId(alignment.getTargetEntityId());
            dto.setEntityCode(alignment.getTargetEntityCode());
            dto.setEntityName(alignment.getTargetEntityName());
            if(alignment.getEntityBlend() != null){
                List<String> nameList = new ArrayList<>();
                dto.setEntityBlend(nameList);
                dto.setBlendSize(nameList.size());
                JSONArray json = JSON.parseArray(alignment.getEntityBlend());
                for (int i = 0; i < json.size(); i++){
                    JSONObject item = json.getJSONObject( i);
                    nameList.add(item.getString("entityName"));
                }
            }
            dto.setStatus(Integer.parseInt(alignment.getStatusFlag()));
            dtoList.add(dto);
        }
        Long total = this.getBaseMapper().similarityCount(entityName);

        long totalPage = BigDecimal.valueOf(total) .divide(BigDecimal.valueOf(pageSize), RoundingMode.UP) .longValue();

        return PageInfo.page(dtoList, total, totalPage, pageNo, pageSize);
    }

    @Override
    public PageInfo<EntityAlignmentDetails> similarityDetailsPage(String id, Long pageNo, Long pageSize) {
        DigitalTwinEntityAlignment alignment = this.getById( id);
        if(alignment == null || alignment.getEntityBlend() == null){
            return new PageInfo<>();
        }
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(alignment.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", alignment.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + alignment.getTwinCode());
        }
        List<EntityAlignmentDetails> alignmentList = new ArrayList<>();
        JSONArray blendArray = JSON.parseArray(alignment.getEntityBlend());
        for (int i = 0; i < blendArray.size(); i++){
            JSONObject item = blendArray.getJSONObject( i);
            EntityAlignmentDetails entity = new EntityAlignmentDetails();
            entity.setEntityId(item.getString("entityId"));
            entity.setEntityCode(item.getString("entityCode"));
            entity.setEntityName(item.getString("entityName"));
            alignmentList.add(entity);
            // 设置实体作用域
            LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                    .abilityCode(alignment.getAbilityCode())
                    .twinCode(alignment.getTwinCode())
                    .entityCode(entity.getEntityCode())
                    .entityDataId(entity.getEntityCode())
                    .build();
            try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
                JSONArray properties = entityProperties(alignment, digitalTwin);
                entity.setProperties(properties);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        int total = alignmentList.size();
        int totalPage = PageUtil.totalPage(total, pageSize.intValue());
        alignmentList = CollUtil.page(pageNo.intValue(), pageSize.intValue(), alignmentList);
        return new PageInfo<>(alignmentList, (long) total, (long)totalPage, pageNo, pageSize);
    }

    public JSONArray entityProperties(DigitalTwinEntityAlignment alignment, DigitalTwin digitalTwin) throws Exception {
        // 循环孪生体所有属性
        JSONArray properties = new JSONArray();
        for(Map.Entry<String, DigitalTwinProperty> entry : digitalTwin.getProperties().entrySet()){
            String propertyCode = entry.getKey();
            if(DigitalTwin.isInnerProperty(propertyCode)){
                continue;
            }
            DataSet dataSet = digitalTwin.getAspectValues(propertyCode, null);
            if(dataSet.isEmpty()){
                log.error("当前孪生体 = {},没有此属性 = {}", alignment.getTwinCode(), propertyCode);
                throw new RuntimeException("当前孪生体 = " + alignment.getTwinCode()+", 没有此属性 = "+propertyCode);
            }
            KVCollection kv = dataSet.getFirstRow();
            JSONArray array = new JSONArray();
            List<FieldDefinition> list1 = dataSet.getSchema().getFields();
            for (FieldDefinition fieldDefinition : list1) {
                Object value = kv.getValue(fieldDefinition.getCode());
                if(value == null){
                    value = "";
                }
                JSONObject json = new JSONObject();
                json.put("fieldName", fieldDefinition.getName());
                json.put("fieldCode", fieldDefinition.getCode());
                json.put("fieldType", fieldDefinition.getDataType());
                json.put("fieldValue", value);
                array.add(json);
            }
            JSONObject map = new JSONObject();
            map.put("propertyList", array);
            map.put("propertyCode", propertyCode);
            properties.add( map);
        }
        return properties;
    }

    @Override
    public boolean entityBlendIgnore(String id, String entityId) {
        DigitalTwinEntityAlignment alignment = this.getById( id);
        if(alignment == null || alignment.getEntityBlend() == null){
            log.error("没有当前alignment对象 {}", id);
            return false;
        }
        List<JSONObject> toRemove = new ArrayList<>();
        JSONArray blendArray = JSON.parseArray(alignment.getEntityBlend());
        for (int i = 0; i < blendArray.size(); i++){
            JSONObject item = blendArray.getJSONObject( i);
            if(item.getString("entityId").equals(entityId)){
                toRemove.add(item);
                break;
            }
        }
        for (JSONObject item : toRemove) {
            blendArray.remove(item);
        }
        alignment.setEntityBlend(blendArray.toJSONString());
        return this.updateById(alignment);
    }

    @Override
    public EntityAlignmentDetails similarityDetails(String id) {
        DigitalTwinEntityAlignment alignment = this.getById( id);
        if(alignment == null){
            return null;
        }
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(alignment.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", alignment.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + alignment.getTwinCode());
        }

        EntityAlignmentDetails entity = new EntityAlignmentDetails();
        entity.setEntityId(alignment.getTargetEntityId());
        entity.setEntityCode(alignment.getTargetEntityCode());
        entity.setEntityName(alignment.getTargetEntityName());
        // 设置实体作用域
        LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                .abilityCode(alignment.getAbilityCode())
                .twinCode(alignment.getTwinCode())
                .entityCode(alignment.getTargetEntityCode())
                .entityDataId(alignment.getTargetEntityCode())
                .build();
        try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
            JSONArray properties = entityProperties(alignment, digitalTwin);
            entity.setProperties( properties);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return entity;
    }

    @Override
    public Map<String, JSONArray> similarityComboBox(String id) {
        DigitalTwinEntityAlignment alignment = this.getById( id);
        if(alignment == null || alignment.getEntityBlend() == null){
            return null;
        }
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(alignment.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", alignment.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + alignment.getTwinCode());
        }
        Map<String, JSONArray> propMap = new HashMap<>();
        JSONArray blendArray = JSON.parseArray(alignment.getEntityBlend());
        for (int i = 0; i < blendArray.size(); i++){
            JSONObject item = blendArray.getJSONObject( i);
            String entityCode = item.getString("entityCode");
            // 设置实体作用域
            LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                    .abilityCode(alignment.getAbilityCode())
                    .twinCode(alignment.getTwinCode())
                    .entityCode(entityCode)
                    .entityDataId(entityCode)
                    .build();
            try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
                for(Map.Entry<String, DigitalTwinProperty> entry : digitalTwin.getProperties().entrySet()){
                    String propertyCode = entry.getKey();
                    if(DigitalTwin.isInnerProperty(propertyCode)){
                        continue;
                    }
                    DataSet dataSet = digitalTwin.getAspectValues(propertyCode, null);
                    if(dataSet.isEmpty()){
                        log.error("当前孪生体 = {},没有此属性 = {}", alignment.getTwinCode(), propertyCode);
                        throw new RuntimeException("当前孪生体 = " + alignment.getTwinCode()+", 没有此属性 = "+propertyCode);
                    }
                    KVCollection kv = dataSet.getFirstRow();
                    JSONArray array = new JSONArray();
                    List<FieldDefinition> list1 = dataSet.getSchema().getFields();
                    for (FieldDefinition fieldDefinition : list1) {
                        Object value = kv.getValue(fieldDefinition.getCode());
                        if(value == null){
                            continue;
                        }
                        JSONObject json = new JSONObject();
                        json.put("fieldName", fieldDefinition.getName());
                        json.put("fieldCode", fieldDefinition.getCode());
                        json.put("propertyCode", propertyCode);
                        json.put("fieldValue", value);
                        JSONArray propArray = propMap.computeIfAbsent(fieldDefinition.getCode(), k -> new JSONArray());
                        propArray.add(json);
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return propMap;
    }

    @Override
    public boolean SetEntityProperties(String id, Map<String, JSONObject> properties) {
        DigitalTwinEntityAlignment alignment = this.getById( id);
        if(alignment == null){
            return false;
        }DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(alignment.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", alignment.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + alignment.getTwinCode());
        }
        Map<String, org.json.JSONObject> propMap = new HashMap<>();
        for(Map.Entry<String, JSONObject> entry : properties.entrySet()){
            String fieldCode = entry.getKey();
            JSONObject property = entry.getValue();
            String propertyCode = property.getString("propertyCode");
            org.json.JSONObject json = propMap.computeIfAbsent(propertyCode, k -> new org.json.JSONObject());
            json.put(fieldCode, property.getString("fieldValue"));
        }

        // 设置实体作用域
        LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                .abilityCode(alignment.getAbilityCode())
                .twinCode(alignment.getTwinCode())
                .entityCode(alignment.getTargetEntityCode())
                .entityDataId(alignment.getTargetEntityCode())
                .build();
        try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
            for(Map.Entry<String, org.json.JSONObject> entry : propMap.entrySet()){
                digitalTwin.setPropertyValues(entry.getKey(), entry.getValue(), alignment.getTargetEntityCode());
            }
        }catch (Exception e) {
            throw new RuntimeException(e);
        }
        alignment.setStatusFlag("2");
        this.updateById(alignment);
        DigitalTwinEntity entity = entityMapper.selectById(alignment.getTargetEntityId());
        entity.setAudit(2);
        entityMapper.updateById(entity);
        return true;
    }

}
