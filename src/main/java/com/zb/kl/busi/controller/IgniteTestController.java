package com.zb.kl.busi.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.IgniteTestService;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityConfig;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtppp.entity.dto.TSDBLlmSaveDto;
import com.zb.kl.kldtppp.tsdb.TSDBPersistence;
import com.zb.kl.kldtskeleton.llm.Message;
import com.zb.kl.kldtskeleton.llm.QAUnit;
import com.zb.kl.kldtskeleton.managers.ZeebeJobWorkerManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityConfigMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityRelationMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.Topology;
import io.camunda.zeebe.client.api.worker.JobWorker;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@Tag(name = "ignite测试接口", description = "ignite测试接口")
@RestController
@RequestMapping("/igniteTest")
public class IgniteTestController {
    @Resource
    private IgniteTestService igniteTestService;
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private DigitalTwinEntityRelationMapper relationMapper;
    @Resource
    private IgniteCacheAble igniteCacheAble;
    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private TwinEntityService twinEntityService;
    @Resource
    private TSDBPersistence tsdbPersistence;

    @GetMapping(value = "/testDigitalTwinEntity")
    public Response testDigitalTwinEntity() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntities();

        return null;
    }
    @Resource
    private ZeebeClient zeebeClient;
    @Resource
    private ZeebeJobWorkerManager zeebeJobWorkerManager;

    @GetMapping(value = "/testGRpc")
    public void testGRpc(){
        try{
            JobWorker jobWorker = zeebeJobWorkerManager.getJobWorker("AIAgent");
            System.out.println("jobWorker is open = " + jobWorker.isOpen());
            Topology topology = zeebeClient.newTopologyRequest().send().join();
            if (!topology.getBrokers().isEmpty()) {
                System.out.println(" Broker 已就绪: " + topology.getBrokers());
            }
        }catch (Exception e){
            System.err.println(" 检查连接失败: " + e.getMessage());
        }
    }

    @Operation(summary = "addObjValue", description = "addObjValue")
    @GetMapping(value = "/addObjValue/{key}")
    public Response<Object> addObjValue(@PathVariable("key") String key) {
        Map<String, Object> dataSourceParam = new HashMap<>();
        dataSourceParam.put("id", "125");
        dataSourceParam.put("dbType", "VLLM");
        dataSourceParam.put("connectionParams", "{\"password\":\"\",\"model\":\"QwQ-32B\",\"host\":\"192.168.20.68\",\"path\":\"v1/chat/completions\",\"port\":3000,\"secretKey\":\"Bearer sk-f11Yuhk0kymwzVBy15Ba991b77A343B684744c4d775e0d95\",\"temperature\":\"0.6\",\"topP\":\"0.95\",\"maxTokens\":\"8000\"}");
        igniteCacheAble.addObjValue(key, dataSourceParam);
        return Response.success();
    }

    @GetMapping(value = "/setAngGetCacheTest")
    public Response setAngGetCacheTest() {
        igniteCacheAble.addValue("name", "yjh");

        igniteCacheAble.getString("name");
        return null;
    }

    @Operation(summary = "setCache", description = "setCache")
    @GetMapping(value = "/setCache/{key}/{value}")
    public Response setCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheAble.addValue(key, value);
        return null;
    }

    @Operation(summary = "addStrCache", description = "addStrCache")
    @GetMapping(value = "/addStrCache/{key}")
    public Response addStrCache(@PathVariable("key") String key, @RequestBody String value) {
        JSONObject jsonObject = JSON.parseObject(value);

        igniteCacheAble.addValue(key, jsonObject.toJSONString());
        return Response.success();
    }

    //ERROR
    @Operation(summary = "addStrCache2", description = "addStrCache2")
    @GetMapping(value = "/addStrCache2/{key}")
    public Response addStrCache2(@PathVariable("key") String key, @RequestBody JSON json) {
        igniteCacheAble.addValue(key, json.toJSONString());
        return Response.success();
    }

    @Operation(summary = "addStrCache3", description = "addStrCache3")
    @GetMapping(value = "/addStrCache3/{key}")
    public Response addStrCache3(@PathVariable("key") String key, @RequestBody Map<String, Object> map) throws JsonProcessingException {
        igniteCacheAble.addValue(key, objectMapper.writeValueAsString(map));
        return Response.success();
    }

    @Operation(summary = "addStrCache4", description = "addStrCache4")
    @GetMapping(value = "/addStrCache4")
    public Response addStrCache4(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Map<String, Object> map) throws JsonProcessingException {;
        igniteCacheAble.addHashValue(key, hashKey, objectMapper.writeValueAsString(map));
        return Response.success();
    }

    @Operation(summary = "getStringCache", description = "getStringCache")
    @GetMapping(value = "/getStringCache/{key}")
    public Response getStringCache(@PathVariable("key") String key) {
        String value = igniteCacheAble.getString(key);
        return Response.success(value);
    }
    @Operation(summary = "getCache", description = "getCache")
    @GetMapping(value = "/getCache/{key}")
    public Response getCache(@PathVariable("key") String key) {
        Object value = igniteCacheAble.getObjValue(key);
        return Response.success(value);
    }

    @Operation(summary = "getCacheDim", description = "getCacheDim")
    @GetMapping(value = "/getCacheDim/{keyPrefix}")
    public Response getCacheDim(@PathVariable("keyPrefix") String keyPrefix) {
        Set<String> keys = igniteCacheAble.scanKeys(keyPrefix);

        Map<String, Object> result = Maps.newHashMap();

        for (String key : keys) {
            result.put(key, igniteCacheAble.getObjValue(key));
        }

        return Response.success(result);
    }

    @Operation(summary = "removeCache", description = "removeCache")
    @GetMapping(value = "/removeCache/{key}")
    public Response removeCache(@PathVariable("key") String key) {
        Object value = igniteCacheAble.delKey(key);
        return Response.success(value);
    }

    @Operation(summary = "getHashEntries", description = "removeCache")
    @GetMapping(value = "/getHashEntries/{key}")
    public Response getHashEntries(@PathVariable("key") String key){
        Map<String, String> hashEntriesResult = igniteCacheAble.getHashEntries(key);
        return Response.success(hashEntriesResult);
    }

    @Operation(summary = "removeHashCache", description = "removeHashCache")
    @GetMapping(value = "/removeHashCache/{key}/{hashKey}")
    public Response removeHashCache(@PathVariable("key") String key, @PathVariable("hashKey") String hashKey) {
        Object value = igniteCacheAble.hashDel(key, hashKey);
        return Response.success(value);
    }

    @Operation(summary = "removeSetCache", description = "removeCache")
    @GetMapping(value = "/removeSetCache/{key}/{value}")
    public Response removeSetCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheAble.delSetValue(key, value);
        return Response.success(value);
    }

    @Operation(summary = "testDbQuery", description = "testDbQuery")
    @GetMapping(value = "/testDbQuery")
    public Response testDbQuery() {
        List<String> idList = igniteTestService.test();
        return Response.success(idList);
    }

    @GetMapping(value = "/removeEntityCache")
    public void removeEntityCache() {
        List<DigitalTwinEntity> list = twinEntityService.getDigitalTwinEntityList(null);
        if(list == null || list.isEmpty()){
            return ;
        }
        for (DigitalTwinEntity entity : list) {
            if(entity.getEntityType() == 3){
                continue;
            }
            if(entity.getEntityType() == 2){
                twinEntityService.deleteById(entity.getId());
            }
            if(entity.getEntityType() == 1){
                twinEntityService.deleteOrganization(entity.getAbilityCode(), entity.getId());
            }
        }
    }

    @GetMapping(value = "/syncEntityRelation")
    public void syncEntityRelation(){
        List<DigitalTwinEntityRelation> list = relationMapper.getEntityRelationList(null, null);
        if(list == null || list.isEmpty()){
            return ;
        }
        for (DigitalTwinEntityRelation relation : list){
            List<DigitalTwinEntity> entityList = digitalTwinEntityMapper.queryEntityByCodeList(relation.getEntityCode(), relation.getAbilityCode());
            if(CollUtil.isEmpty(entityList)){
                relationMapper.deleteById(relation.getId());
                continue;
            }
            DigitalTwinEntity entity = entityList.get(0);
            relation.setEntityName(entity.getEntityName()).setEntityId(entity.getId()).setEntityType(entity.getEntityType())
                    .setTwinId(entity.getTwinId()).setTwinCode(entity.getTwinCode()).setTwinName(entity.getTwinName())
                    .setRelationCode(entity.getRelationCode()).setRelationName(entity.getRelationName()).setManageCenterFlag(0);
            relationMapper.update(relation);
        }
    }

    @GetMapping(value = "/entitySyncRelation")
    public void entitySyncRelation(){
        List<DigitalTwinEntity> list = digitalTwinEntityMapper.listDigitalSystemEntities();
        if(list == null || list.isEmpty()){
            return ;
        }
        for (DigitalTwinEntity entity : list){
            if(entity.getEntityType() == 3){
                continue;
            }
            DigitalTwinEntity param = new DigitalTwinEntity();
            param.setAbilityCode(entity.getAbilityCode());
            param.setIdList(Collections.singletonList(entity.getId()));
            long count = relationMapper.countPage(param);
            if(count > 0){
                continue;
            }
            if(StrUtil.isNotEmpty(entity.getOrganizationId())){
                String[] orgIdList = entity.getOrganizationId().split(",");
                for(String organizationId : orgIdList){
                    DigitalTwinEntityRelation relation = new DigitalTwinEntityRelation();
                    relation.setId(IdUtil.getSnowflakeNextId()+"").setEntityId(entity.getId()).setEntityCode(entity.getEntityCode())
                            .setEntityName(entity.getEntityName()).setEntityType(entity.getEntityType()).setTwinId(entity.getTwinId())
                            .setTwinCode(entity.getTwinCode()).setTwinName(entity.getTwinName()).setAbilityCode(entity.getAbilityCode())
                            .setOrganizationId(organizationId).setRelationCode(entity.getRelationCode()).setRelationName(entity.getRelationName())
                            .setManageCenterFlag(0).setCreateTime(new Date()).setUpdateTime(new Date());
                    relationMapper.save(relation);
                }
            }else{
                DigitalTwinEntityRelation relation = new DigitalTwinEntityRelation();
                relation.setId(IdUtil.getSnowflakeNextId()+"").setEntityId(entity.getId()).setEntityCode(entity.getEntityCode())
                        .setEntityName(entity.getEntityName()).setEntityType(entity.getEntityType()).setTwinId(entity.getTwinId())
                        .setTwinCode(entity.getTwinCode()).setTwinName(entity.getTwinName()).setAbilityCode(entity.getAbilityCode())
                        .setOrganizationId(entity.getOrganizationId()).setRelationCode(entity.getRelationCode()).setRelationName(entity.getRelationName())
                        .setManageCenterFlag(0).setCreateTime(new Date()).setUpdateTime(new Date());
                relationMapper.save(relation);
            }
        }
    }

    @GetMapping(value = "/hBaseTest")
    public void test(){
        QAUnit qaUnit = new QAUnit().setQuestion(new Message().setRole("user").setContent("别学我说话")).setAnswer(new Message().setRole("assistant").setContent("就学就学！！"));
        TSDBLlmSaveDto t = new TSDBLlmSaveDto();
        t.setSessionId("111111111");
        t.setContent(qaUnit.toJson(t.getSessionId()));
        t.setAbilityCode("222222222");
        tsdbPersistence.saveLlmChatHistory(t);

        List<Map<String, Object>> list = tsdbPersistence.getLlmChatHistory("111111111");
        if(list != null && !list.isEmpty()){
            Object object = list.get(0).get("dps");
            if(object != null){
                LinkedHashMap<String, Object> map = (LinkedHashMap<String, Object>) object;
                for(Map.Entry<String, Object> entry : map.entrySet()){
                    String json = entry.getValue().toString();
                    QAUnit qa = new QAUnit();
                    qa.fromJson(json);
                    System.out.println(qa);
                }
            }
        }
    }

    @Resource
    private DigitalTwinEntityConfigMapper llmConfigurationMapper;
    @Resource
    private DigitalTwinEntityConfigMapper  digitalTwinEntityConfigMapper;
    @GetMapping(value = "/oldConfigToNewConfig")
    public void oldConfigToNewConfig() throws Exception {
        List<DigitalTwinEntityConfig> list = llmConfigurationMapper.selectList(new LambdaQueryWrapper<>());
        if(list.isEmpty()){
            return;
        }
        for(DigitalTwinEntityConfig configuration : list){
            if(configuration.getConfigInfo() == null || configuration.getConfigInfo().isEmpty()){
                continue;
            }
            org.json.JSONObject json = new org.json.JSONObject(configuration.getConfigInfo());
            DataSet dataSet = DataSet.fromJSON(json);
            KVCollection row = dataSet.getFirstRow();
            if(row == null){
                return;
            }
            DigitalTwinEntityConfig config = new DigitalTwinEntityConfig();
            config.setId(configuration.getId()).setEntityId(configuration.getEntityId()).setEntityCode(configuration.getEntityCode()).setCreateTime(configuration.getCreateTime()).setUpdateTime(configuration.getUpdateTime());

            org.json.JSONObject jsonObject = new org.json.JSONObject();
            if(row.containsKey("systemPrompt") || row.containsKey("nextStepPrompt")){
                JSONArray promptArray = new JSONArray();
                org.json.JSONObject promptObj = new org.json.JSONObject();
                if(row.containsKey("systemPrompt")){
                    promptObj.put("systemPrompt", row.getStringValue("systemPrompt"));
                }
                if(row.containsKey("nextStepPrompt")){
                    promptObj.put("userPrompt", row.getStringValue("nextStepPrompt"));
                }
                promptArray.put(promptObj);
                jsonObject.put("prompt", promptArray);
            }
            if(row.containsKey("vllmDatasource")){
                JSONArray array = new JSONArray();
                org.json.JSONObject obj = new org.json.JSONObject();
                obj.put("vllmDatasource", row.getStringValue("vllmDatasource"));
                array.put(obj);
                jsonObject.put("datasource", array);
            }
            if(row.containsKey("toolCodeArray")){
                JSONArray array = new JSONArray();
                org.json.JSONObject obj = new org.json.JSONObject();
                obj.put("toolCodeArray", new org.json.JSONObject(row.getStringValue("toolCodeArray")));
                array.put(obj);
                jsonObject.put("toolList", array);
            }
            config.setConfigInfo(jsonObject.toString());
            digitalTwinEntityConfigMapper.insertOrUpdate(config);
        }
    }

}
