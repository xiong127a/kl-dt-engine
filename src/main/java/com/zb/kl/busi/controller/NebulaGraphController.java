package com.zb.kl.busi.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.zb.kl.busi.service.EntitySimilarityService;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityConfig;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.nebula.*;
import com.zb.kl.kldtppp.graphdb.GraphDBOperations;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityConfigMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: wyt
 * @CreateTime: 2025-09-15  11:16
 * @Description: TODO
 */
@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("/nebulaGraph")
public class NebulaGraphController {

    private final GraphDBOperations graphDBOperations;
    private final DigitalTwinEntityConfigMapper configMapper;
    private final DigitalTwinEntityMapper entityMapper;
    private final EntitySimilarityService entitySimilarityService;

    /**
     * 关系属性添加到知识图谱中
     */
    @PostMapping(value = "addKnowledgeGraphEdgeColumns")
    public Response addKnowledgeGraphEdgeColumns(@RequestBody KnowledgeGraphEdgeColumnsDto request){

        try {
            if(StrUtil.isEmpty(request.getGraphEntityCode()) || CollUtil.isEmpty(request.getKgNebulaEdgeSchemaList())){
                throw new StatusCodeException(StatusCode.E_INVALID_PARAM, "参数错误");
            }
            DigitalTwinEntity entity = entityMapper.queryEntityByCode(request.getGraphEntityCode());
            if(entity == null){
                throw new StatusCodeException(StatusCode.E_NOT_FOUND, "实体不存在");
            }
            DigitalTwinEntityConfig configuration = configMapper.getByEntityCode(request.getGraphEntityCode());
            log.info("configuration={}", JSON.toJSON(configuration));
            // 如果configuration为null，则直接创建新的配置
            if (configuration == null) {
                JSONObject settingInfo = configAssemble(request);
                // 创建新的配置对象
                DateTime dateTime = DateTime.now();
                configuration = new DigitalTwinEntityConfig();
                configuration.setId(String.valueOf(IdUtil.getSnowflakeNextId()));
                configuration.setEntityId(entity.getId());
                configuration.setEntityCode(request.getGraphEntityCode());
                configuration.setConfigInfo(settingInfo.toString());
                configuration.setCreateTime(dateTime);
                configuration.setUpdateTime(dateTime);
                // 保存配置
                configMapper.insertOrUpdate(configuration);

                // 直接调用addKnowledgeGraphEdgeColumns方法
                return graphDBOperations.addKnowledgeGraphEdgeColumns(request);
            }
            // 如果configuration存在但configInfo为空，则创建新的settingInfo
            if (StringUtils.isBlank(configuration.getConfigInfo())) {
                JSONObject settingInfo = configAssemble(request);
                configuration.setConfigInfo(settingInfo.toString());

                // 保存配置
                configMapper.insertOrUpdate(configuration);

                // 直接调用addKnowledgeGraphEdgeColumns方法
                return graphDBOperations.addKnowledgeGraphEdgeColumns(request);
            }

            JSONObject settingInfo = new JSONObject(configuration.getConfigInfo());

            log.info("settingInfo={}", settingInfo);

            if (!settingInfo.has("KGNebulaEdgeSchema") || settingInfo.getJSONArray("KGNebulaEdgeSchema").isEmpty()) {
                log.info("该实体[%s] 没有KGNebulaEdgeSchema配置", ThreadLocalUtil.getEntityCode());
                throw StatusCodeException.error(StatusCode.E_NOT_FOUND, String.format("该实体[%s] 没有KGNebulaEdgeSchema配置", ThreadLocalUtil.getEntityCode()));
            }

            // 提取所有已存在的propertyCode
            Set<String> existingCodes = new HashSet<>();
            JSONArray dataArray = settingInfo.getJSONArray("KGNebulaEdgeSchema");
            for(int i = 0; i < dataArray.length(); i++){
                JSONObject data = dataArray.getJSONObject( i);
                String propertyCode = data.getString("propertyCode");

                existingCodes.add(propertyCode);
            }

            // 直接过滤出不存在的propertyCode
            List<KGNebulaEdgeSchemaDto> propertyCodes = request.getKgNebulaEdgeSchemaList().stream()
                    .filter(schema -> !existingCodes.contains(schema.getPropertyCode()))
                    .toList();
            if(!propertyCodes.isEmpty()){
                for(KGNebulaEdgeSchemaDto dto : propertyCodes){
                    dataArray.put(new JSONObject()
                            .put("propertyCode", dto.getPropertyCode())
                            .put("propertyName", dto.getPropertyName())
                            .put("dataType", dto.getDataType())
                            .put("allowNull", dto.getAllowNull())
                            .put("defaultValue", dto.getDefaultValue()));
                }
                settingInfo.put("KGNebulaEdgeSchema", dataArray);
                configuration.setConfigInfo(settingInfo.toString());
                configMapper.insertOrUpdate(configuration);

                request.setKgNebulaEdgeSchemaList(propertyCodes);
                return graphDBOperations.addKnowledgeGraphEdgeColumns(request);
            }

            return Response.success();
        } catch (Exception e) {
            log.error("addKnowledgeGraphEdgeColumns error,e={}", e);
            return Response.failure(-1, "添加字段失败:" + e);
        }
    }

    public JSONObject configAssemble(KnowledgeGraphEdgeColumnsDto request){
        JSONObject settingInfo = new JSONObject();
        JSONArray dataArray = new JSONArray();

        // 将request中的数据添加到新的配置中
        for(KGNebulaEdgeSchemaDto dto : request.getKgNebulaEdgeSchemaList()){
            dataArray.put(new JSONObject()
                    .put("propertyCode", dto.getPropertyCode())
                    .put("propertyName", dto.getPropertyName())
                    .put("dataType", dto.getDataType())
                    .put("allowNull", dto.getAllowNull())
                    .put("defautlValue", dto.getDefaultValue()));
        }

        settingInfo.put("KGNebulaEdgeSchema", dataArray);
        return settingInfo;
    }


    /**
     * 删除关系属性
     */
    @PostMapping(value = "deleteKnowledgeGraphEdgeColumns")
    public Response deleteKnowledgeGraphEdgeColumns(@RequestBody KnowledgeGraphEdgeColumnsDto request){
        if(StrUtil.isEmpty(request.getGraphEntityCode()) || CollUtil.isEmpty(request.getKgNebulaEdgeSchemaList())){
            throw new StatusCodeException(StatusCode.E_INVALID_PARAM, "参数错误");
        }
        DigitalTwinEntityConfig configuration = configMapper.getByEntityCode(request.getGraphEntityCode());
        if(configuration == null){
            throw new StatusCodeException(StatusCode.E_NOT_FOUND, "配置不存在");
        }
        JSONObject settingInfo = new JSONObject(configuration.getConfigInfo());
        if (!settingInfo.has("KGNebulaEdgeSchema") || settingInfo.getJSONArray("KGNebulaEdgeSchema").isEmpty()) {
            throw StatusCodeException.error(StatusCode.E_NOT_FOUND, String.format("该实体[%s] 没有prompt节点", ThreadLocalUtil.getEntityCode()));
        }
        JSONArray dataArray = settingInfo.getJSONArray("KGNebulaEdgeSchema");

        // 获取需要删除的propertyCode列表
        Set<String> deleteCodes = request.getKgNebulaEdgeSchemaList().stream()
                .map(KGNebulaEdgeSchemaDto::getPropertyCode)
                .collect(Collectors.toSet());

        // 创建新的JSONArray，只保留不需要删除的数据
        JSONArray newArray = new JSONArray();
        for(int i = 0; i < dataArray.length(); i++){
            JSONObject data = dataArray.getJSONObject(i);
            String propertyCode = data.getString("propertyCode");

            // 如果propertyCode不在删除列表中，则保留
            if (!deleteCodes.contains(propertyCode)) {
                newArray.put(data);
            }
        }
        // 更新配置
        settingInfo.put("KGNebulaEdgeSchema", newArray);
        configuration.setConfigInfo(settingInfo.toString());
        configMapper.insertOrUpdate(configuration);

        return graphDBOperations.deleteKnowledgeGraphEdgeColumns(request);
    }

    /**
     * 插入关系数据
     */
    @PostMapping(value = "insertKnowledgeGraphEdgeData")
    public Response insertKnowledgeGraphEdgeData(@RequestBody KnowledgeGraphEdgeDataInsertDto request){
        if(CollUtil.isEmpty(request.getRelaPropList())){
            throw new StatusCodeException(StatusCode.E_INVALID_PARAM, "参数错误");
        }
        String entityCode = request.getGraphEntityCode();

        //通过实体code查询实体
        DigitalTwinEntity entity = entityMapper.queryEntityByCode(entityCode);
        if(entity == null){
            return Response.failure(-1, "实体不存在,实体code="+entityCode);
        }
        //要添加的字段
        List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();

        // 提取所有已存在的propertyCode
        /*Set<String> existingCodes = new HashSet<>();
        //下面4个关系属性是默认的,在配置里面没有,手动加上
        existingCodes.add("abilityCode");
        existingCodes.add("relationCode");
        existingCodes.add("relationName");
        existingCodes.add("linkType");

        //获取实体配置
        DigitalTwinEntityConfig configuration = configMapper.getByEntityCode(entityCode);
        if(configuration != null){
            JSONObject settingInfo = new JSONObject(configuration.getConfigInfo());
            if (!settingInfo.has("KGNebulaEdgeSchema") || settingInfo.getJSONArray("KGNebulaEdgeSchema").isEmpty()) {
                return Response.failure(-1, "该实体[%s]配置项 没有KGNebulaEdgeSchema节点");
            }
            JSONArray dataArray = settingInfo.getJSONArray("KGNebulaEdgeSchema");
            for(int i = 0; i < dataArray.length(); i++){
                JSONObject data = dataArray.getJSONObject( i);
                String propertyCode = data.getString("propertyCode");
                existingCodes.add(propertyCode);
            }
            List<TwinEntityRelaPropDto> relaPropList2 = relaPropList.stream().filter(prop -> existingCodes.contains(prop.getEntityRelaPropCode())).toList();
            if(relaPropList2.isEmpty()){
                //throw new StatusCodeException(StatusCode.E_INVALID_PARAM, "relaPropList is null");
                return Response.failure(-1, "relaPropList中字段不存在");
            }
        }*/

        request.setRelaPropList(relaPropList);
        return graphDBOperations.insertKnowledgeGraphEdgeData(request);
    }

    /**
     * 删除关系数据
     */
    @PostMapping(value = "deleteKnowledgeGraphEdgeData")
    public Response deleteKnowledgeGraphEdgeData(@RequestBody KnowledgeGraphEdgeDataDeleteDto request){
        return graphDBOperations.deleteKnowledgeGraphEdgeData(request);
    }

    /**
     * 关系和属性管理-编辑回显
     */
    @PostMapping(value = "getKnowledgeGraphEdgeColumns")
    public Response getKnowledgeGraphEdgeColumns(@RequestBody KnowledgeGraphEdgeCreateDto request){
        return graphDBOperations.getKnowledgeGraphEdgeColumns(request);
    }

    /**
     * 查询图谱关系表属性字段
     * @param request
     * @return
     */
    @PostMapping(value = "getRelationProperties")
    public Response getRelationProperties(@RequestBody KnowledgeGraphEdgeCreateDto request){
        return graphDBOperations.getRelationProperties(request);
    }

    /**
     * 实体关系管理-编辑回显
     */
    @PostMapping(value = "getKnowledgeGraphEdgeData")
    public Response getKnowledgeGraphEdgeData(@RequestBody KnowledgeGraphEdgeDataQueryDto request){
        return graphDBOperations.getKnowledgeGraphEdgeData(request);
    }

    /**
     * 相似度检测分页
     */
    @GetMapping(value = "similarityPage")
    public Response similarityPage(String twinCode, String entityName, Long pageNo, Long pageSize){
        return Response.success(entitySimilarityService.similarityPage(twinCode, entityName, pageNo, pageSize));
    }

    /**
     * 删除相似度检测结果
     */
    @GetMapping(value = "similarityDeleteById")
    public Response similarityDeleteById(String id){
        if(entitySimilarityService.removeById( id)){
            return Response.success();
        }
        return Response.failure();
    }

    /**
     * 相似度检测详情分页
     */
    @GetMapping(value = "similarityDetailsPage")
    public Response similarityDetailsPage(String id, Long pageNo, Long pageSize){
        return Response.success(entitySimilarityService.similarityDetailsPage(id, pageNo, pageSize));
    }

    /**
     * 相似度检测详情
     */
    @GetMapping(value = "similarityDetails")
    public Response similarityDetails(String id){
        return Response.success(entitySimilarityService.similarityDetails(id));
    }

    /**
     * 获取相似度检测详情下拉框
     */
    @GetMapping(value = "similarityComboBox")
    public Response similarityComboBox(String id){
        return Response.success(entitySimilarityService.similarityComboBox(id));
    }

    /**
     * 忽略实体融合
     */
    @GetMapping(value = "entityBlendIgnore")
    public Response entityBlendIgnore(String id, String entityId){
        if(entitySimilarityService.entityBlendIgnore(id, entityId)){
            return Response.success();
        }
        return Response.failure();
    }

    /**
     * 合并
     */
    @GetMapping(value = "merge")
    public Response<Void> merge(String entityCode){
        if(entitySimilarityService.merge(entityCode)){
            return Response.success();
        }
        return Response.failure();
    }
}
