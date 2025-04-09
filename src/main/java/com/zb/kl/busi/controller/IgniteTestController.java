package com.zb.kl.busi.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.IgniteTestService;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityRelationMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;

@Slf4j
@Api(value = "ignite测试接口", tags = "ignite测试接口")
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

    @GetMapping(value = "/testDigitalTwinEntity")
    public Response testDigitalTwinEntity() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntities();

        return null;
    }

    @GetMapping(value = "/setAngGetCacheTest")
    public Response setAngGetCacheTest() {
        igniteCacheAble.addValue("name", "yjh");

        igniteCacheAble.getString("name");
        return null;
    }

    @ApiOperation(value = "setCache", notes = "setCache")
    @GetMapping(value = "/setCache/{key}/{value}")
    public Response setCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheAble.addValue(key, value);
        return null;
    }

    @ApiOperation(value = "addStrCache", notes = "addStrCache")
    @GetMapping(value = "/addStrCache/{key}")
    public Response addStrCache(@PathVariable("key") String key, @RequestBody String value) {
        JSONObject jsonObject = JSON.parseObject(value);

        igniteCacheAble.addValue(key, jsonObject.toJSONString());
        return Response.success();
    }

    //ERROR
    @ApiOperation(value = "addStrCache2", notes = "addStrCache2")
    @GetMapping(value = "/addStrCache2/{key}")
    public Response addStrCache2(@PathVariable("key") String key, @RequestBody JSON json) {
        igniteCacheAble.addValue(key, json.toJSONString());
        return Response.success();
    }

    @ApiOperation(value = "addStrCache3", notes = "addStrCache3")
    @GetMapping(value = "/addStrCache3/{key}")
    public Response addStrCache3(@PathVariable("key") String key, @RequestBody Map<String, Object> map) throws JsonProcessingException {
        igniteCacheAble.addValue(key, objectMapper.writeValueAsString(map));
        return Response.success();
    }

    @ApiOperation(value = "addStrCache4", notes = "addStrCache4")
    @GetMapping(value = "/addStrCache4")
    public Response addStrCache4(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Map<String, Object> map) throws JsonProcessingException {;
        igniteCacheAble.addHashValue(key, hashKey, objectMapper.writeValueAsString(map));
        return Response.success();
    }

    @ApiOperation(value = "getStringCache", notes = "getStringCache")
    @GetMapping(value = "/getStringCache/{key}")
    public Response getStringCache(@PathVariable("key") String key) {
        String value = igniteCacheAble.getString(key);
        return Response.success(value);
    }
    @ApiOperation(value = "getCache", notes = "getCache")
    @GetMapping(value = "/getCache/{key}")
    public Response getCache(@PathVariable("key") String key) {
        Object value = igniteCacheAble.getObjValue(key);
        return Response.success(value);
    }

    @ApiOperation(value = "getCacheDim", notes = "getCacheDim")
    @GetMapping(value = "/getCacheDim/{keyPrefix}")
    public Response getCacheDim(@PathVariable("keyPrefix") String keyPrefix) {
        Set<String> keys = igniteCacheAble.scanKeys(keyPrefix);

        Map<String, Object> result = Maps.newHashMap();

        for (String key : keys) {
            result.put(key, igniteCacheAble.getObjValue(key));
        }

        return Response.success(result);
    }

    @ApiOperation(value = "removeCache", notes = "removeCache")
    @GetMapping(value = "/removeCache/{key}")
    public Response removeCache(@PathVariable("key") String key) {
        Object value = igniteCacheAble.delKey(key);
        return Response.success(value);
    }

    @ApiOperation(value = "getHashEntries", notes = "removeCache")
    @GetMapping(value = "/getHashEntries/{key}")
    public Response getHashEntries(@PathVariable("key") String key){
        Map<String, String> hashEntriesResult = igniteCacheAble.getHashEntries(key);
        return Response.success(hashEntriesResult);
    }

    @ApiOperation(value = "removeHashCache", notes = "removeHashCache")
    @GetMapping(value = "/removeHashCache/{key}/{hashKey}")
    public Response removeHashCache(@PathVariable("key") String key, @PathVariable("hashKey") String hashKey) {
        Object value = igniteCacheAble.hashDel(key, hashKey);
        return Response.success(value);
    }

    @ApiOperation(value = "removeSetCache", notes = "removeCache")
    @GetMapping(value = "/removeSetCache/{key}/{value}")
    public Response removeSetCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheAble.delSetValue(key, value);
        return Response.success(value);
    }

    @ApiOperation(value = "testDbQuery", notes = "testDbQuery")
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

}
