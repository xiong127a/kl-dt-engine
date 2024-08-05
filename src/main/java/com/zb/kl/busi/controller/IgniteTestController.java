package com.zb.kl.busi.controller;

import com.google.common.collect.Maps;
import com.zb.kl.busi.service.IgniteTestService;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheService;
import com.zb.kl.kldtskeleton.utils.IgniteCacheUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Api(value = "ignite测试接口", tags = "ignite测试接口")
@RestController
@RequestMapping("/igniteTest")
public class IgniteTestController {
    @Resource
    private IgniteTestService igniteTestService;
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;

    @GetMapping(value = "/testDigitalTwinEntity")
    public Response testDigitalTwinEntity() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntities();

        return null;
    }

    @GetMapping(value = "/setAngGetCacheTest")
    public Response setAngGetCacheTest() {
        IgniteCacheService.put("name", "yjh");

        IgniteCacheService.get("name");
        return null;
    }

    @ApiOperation(value = "setCache", notes = "setCache")
    @GetMapping(value = "/setCache/{key}/{value}")
    public Response setCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        IgniteCacheService.put(key, value);
        return null;
    }

    @ApiOperation(value = "getCache", notes = "getCache")
    @GetMapping(value = "/getCache/{key}")
    public Response getCache(@PathVariable("key") String key) {
        Object value = IgniteCacheService.get(key);
        return Response.success(value);
    }

    @ApiOperation(value = "getCacheDim", notes = "getCacheDim")
    @GetMapping(value = "/getCacheDim/{keyPrefix}")
    public Response getCacheDim(@PathVariable("keyPrefix") String keyPrefix) {
        Set<String> keys = IgniteCacheUtil.scanKeys(keyPrefix);

        Map<String, Object> result = Maps.newHashMap();

        for (String key : keys) {
            result.put(key, IgniteCacheUtil.getObjValue(key));
        }

        return Response.success(result);
    }

    @ApiOperation(value = "removeCache", notes = "removeCache")
    @GetMapping(value = "/removeCache/{key}")
    public Response removeCache(@PathVariable("key") String key) {
        Object value = IgniteCacheUtil.delKey(key);
        return Response.success(value);
    }

    @ApiOperation(value = "removeHashCache", notes = "removeHashCache")
    @GetMapping(value = "/removeHashCache/{key}/{hashKey}")
    public Response removeHashCache(@PathVariable("key") String key, @PathVariable("hashKey") String hashKey) {
        Object value = IgniteCacheUtil.hashDel(key, hashKey);
        return Response.success(value);
    }

    @ApiOperation(value = "testDbQuery", notes = "testDbQuery")
    @GetMapping(value = "/testDbQuery")
    public Response testDbQuery() {
        List<String> idList = igniteTestService.test();
        return Response.success(idList);
    }


}
