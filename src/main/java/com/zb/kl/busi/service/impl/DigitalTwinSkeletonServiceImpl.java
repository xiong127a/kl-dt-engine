package com.zb.kl.busi.service.impl;

import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtppp.entity.dto.ColumnValue;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.service.DigitalTwinSkeletonService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 孪生体骨架服务类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DigitalTwinSkeletonServiceImpl implements DigitalTwinSkeletonService {

    @Resource
    TwinEntityService twinEntityService;
    @Resource
    DigitalTwinEntityMapper digitalTwinEntityMapper;

    private static final String vectorTableName = "digital_twin_entity";
    private static final List<String> vectorFieldName = List.of("ability_code","entity_id","entity_code","entity_name","twin_id","twin_code","twin_name","organization_id","organization_code","attributes","entity_attributes_vector-float_vector");

    /**
     * 实体入向量库
     *
     * @param entity
     * @return
     */
    @Override
    public APIResponse<Object> saveEntityToVectorDB(DigitalTwinEntity entity) {
        try {
            //TODO 增加向量库开关
            //if (ymlPropConfig.getVectorEnabled()) {
            //向量库保存实体
            TableData tableData = new TableData();
            List<ColumnValue> documentData = new ArrayList<>();
            tableData.setDocumentData(documentData);
            tableData.setTableName(vectorTableName);
            // 添加列数据
            addColumnValue(tableData, entity);
            // 获取孪生体实例对象
            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(entity.getTwinCode());
            if (null == digitalTwin) {
                log.error("没有当前孪生体 {}", entity.getTwinCode());
                return APIResponse.failure(-1, "没有当前孪生体:"+entity.getTwinCode());
            }
            if(digitalTwin.getProperties() == null){
                log.error("孪生体 {} 属性为空", entity.getTwinCode());
                return APIResponse.failure(-1, "孪生体:"+entity.getTwinCode()+" 属性为空");
            }
            //入向量库
            twinEntityService.entityPropToVector(entity, digitalTwin, tableData);

        } catch (Exception e) {
            log.error("saveEntityToVectorDB异常,e：", e);
        }
        return APIResponse.success();
    }

    /**
     * 向量库-更新实体
     *
     * @param entityCode
     * @return
     */
    @Override
    public APIResponse<Object> updateEntityToVectorDB(String entityCode) {
        //TODO 加上开关
        //if (ymlPropConfig.getVectorDBEnabled()) {
        try {
            log.info("更新向量库实体:{}", entityCode);
            DigitalTwinEntity entity = digitalTwinEntityMapper.queryEntityByCode(entityCode);
            TableData tableData = new TableData();
            List<ColumnValue> documentData = new ArrayList<>();
            tableData.setDocumentData(documentData);
            tableData.setTableName(vectorTableName);
            // 添加列数据
            addColumnValue(tableData, entity);
            // 获取孪生体实例对象
            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(entity.getTwinCode());
            if (null == digitalTwin) {
                log.error("没有当前孪生体 {}", entity.getTwinCode());
                return APIResponse.failure(-1, "没有当前孪生体:"+entity.getTwinCode());
            }
            if(digitalTwin.getProperties() == null){
                log.error("孪生体 {} 属性为空", entity.getTwinCode());
                return APIResponse.failure(-1, "孪生体:"+entity.getTwinCode()+" 属性为空");
            }
            // 更新向量库实体:先删除再插入
            twinEntityService.entityPropToVector(entity, digitalTwin, tableData);
        } catch (Exception e) {
            log.error("updateEntityToVectorDB异常,e：", e);
        }
        return APIResponse.success();
    }

    public void addColumnValue(TableData tableData, DigitalTwinEntity entity){
        tableData.addColumnValue("ability_code", entity.getAbilityCode(), false);
        tableData.addColumnValue("entity_id", entity.getId(), false);
        tableData.addColumnValue("entity_code", entity.getEntityCode(), false);
        tableData.addColumnValue("entity_name", entity.getEntityName(), false);
        tableData.addColumnValue("twin_id", entity.getTwinId(), false);
        tableData.addColumnValue("twin_code", entity.getTwinCode(), false);
        tableData.addColumnValue("twin_name", entity.getTwinName(), false);
        tableData.addColumnValue("organization_id", entity.getOrganizationId(), false);
        tableData.addColumnValue("organization_code", entity.getOrganizationCode(), false);
    }

}