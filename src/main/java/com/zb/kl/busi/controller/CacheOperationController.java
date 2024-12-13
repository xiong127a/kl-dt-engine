package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Api(value = "ignite缓存操作", tags = "ignite缓存操作")
@RestController
@RequestMapping("/cache")
public class CacheOperationController {
    @Resource
    private IgniteCacheAble igniteCacheAble;
    @Resource
    private ObjectMapper objectMapper;

    /*************************************** STRING  START***************************************************/
    @ApiOperation(value = "addKStrVStrCache", notes = "添加String类型的缓存，value为String类型")
    @GetMapping(value = "/addKStrVStrCache")
    public Response<Boolean> addKStrVStrCache(@RequestParam("key") String key, @RequestBody String value) {
        igniteCacheAble.addValue(key, value);
        return Response.success();
    }

    @ApiOperation(value = "addKStrVObjectCache", notes = "添加String类型的缓存，value为Object类型")
    @GetMapping(value = "/addKStrVObjectCache")
    public Response<Boolean> addKStrVObjectCache(@RequestParam("key") String key, @RequestBody Object object) {
        igniteCacheAble.addObjValue(key, object);
        return Response.success();
    }

    @ApiOperation(value = "addKStrVSetCache", notes = "添加String类型的缓存，value为Set类型")
    @GetMapping(value = "/addKStrVSetCache")
    public Response<Boolean> addKStrVSetCache(@RequestParam("key") String key, @RequestBody Set<String> set) {
        igniteCacheAble.addObjValue(key, set);
        return Response.success();
    }

    @ApiOperation(value = "addKStrVJSONCache", notes = "添加String类型的缓存，value为JSON类型")
    @GetMapping(value = "/addKStrVJSONCache")
    public Response<Boolean> addKStrVJSONCache(@RequestParam("key") String key, @RequestBody Map<String, Object> map) throws JsonProcessingException {
        igniteCacheAble.addValue(key, objectMapper.writeValueAsString(map));
        return Response.success();
    }
    /* ************************************ STRING  END***************************************************/

    /************************************* HASH  START***************************************************/
    @ApiOperation(value = "addKHashVStrCache", notes = "添加Hash类型的缓存，hashValue为String类型")
    @GetMapping(value = "/addKHashVStrCache")
    public Response<Boolean> addKHashVStrCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestParam("hashValue") String hashValue) {
        igniteCacheAble.addHashValue(key, hashKey, hashValue);
        return Response.success();
    }

    @ApiOperation(value = "addKHashVObjectCache", notes = "添加Hash类型的缓存，hashValue为Object类型")
    @GetMapping(value = "/addKHashVObjectCache")
    public Response<Boolean> addKHashVObjectCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Object hashValue) {
        igniteCacheAble.addHashValue(key, hashKey, hashValue);
        return Response.success();
    }

    @ApiOperation(value = "addKHashVJSONCache", notes = "添加Hash类型的缓存，hashValue为JSON类型")
    @GetMapping(value = "/addKHashVJSONCache")
    public Response<Boolean> addKHashVJSONCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Map<String, Object> map) throws JsonProcessingException {
        igniteCacheAble.addHashValue(key, hashKey, objectMapper.writeValueAsString(map));
        return Response.success();
    }

    @ApiOperation(value = "removeHashCache", notes = "移除Hash缓存")
    @GetMapping(value = "/removeHashCache")
    public Response<Boolean> removeHashCache(@RequestParam("key") String key, @RequestParam("hashKey") Object hashKey) {
        boolean value = igniteCacheAble.hashDel(key, hashKey);
        return Response.success(value);
    }

    @ApiOperation(value = "getHashValue", notes = "查询Hash缓存")
    @GetMapping(value = "/getHashValue")
    public Response<Object> getHashValue(@RequestParam("key") String key, @RequestParam("hashKey") Object hashKey) {
        Object hashValue = igniteCacheAble.getHashValue(key, hashKey);

        return Response.success(hashValue);
    }
    /* ************************************ HASH  END***************************************************/

    /************************************* COMMON OPERATION START *******************************************/
    @ApiOperation(value = "getCache", notes = "根据key精确查询缓存")
    @GetMapping(value = "/getCache")
    public Response<Object> getCache(@RequestParam("key") String key) {
        Object value = igniteCacheAble.getObjValue(key);

        if (value instanceof Map<?, ?> map) {
            //TODO map value 为null时，返回数据为空
            Map<String, Object> m = (Map<String, Object>) map;

            for (Map.Entry<String, Object> entry : m.entrySet()) {
                if (null == entry.getValue()) {
                    entry.setValue("Placeholder mark");
                }
            }

            return Response.success(m);
        }

        return Response.success(value);
    }

    @ApiOperation(value = "getCacheDim", notes = "根据key前缀模糊查询缓存")
    @GetMapping(value = "/getCacheDim")
    public Response<Object> getCacheDim(@RequestParam("keyPrefix") String keyPrefix) {
        Map<String, Object> result = Maps.newHashMap();

        for (String key : igniteCacheAble.scanKeys(keyPrefix)) {

            Object value = igniteCacheAble.getObjValue(key);
            if (value instanceof Map<?, ?> map) {
                //TODO map value 为null时，返回数据为空
                Map<String, Object> m = (Map<String, Object>) map;

                for (Map.Entry<String, Object> entry : m.entrySet()) {
                    if (null == entry.getValue()) {
                        entry.setValue("Placeholder mark");
                    }
                }

                result.put(key, m);

                continue;
            }

            result.put(key, value);
        }

        return Response.success(result);
    }

    @ApiOperation(value = "removeCache", notes = "移除缓存")
    @GetMapping(value = "/removeCache")
    public Response<Boolean> removeCache(@RequestParam("key") String key) {
        boolean value = igniteCacheAble.delKey(key);
        return Response.success(value);
    }

    @ApiOperation(value = "dimRemoveCache", notes = "模糊匹配移除缓存")
    @GetMapping(value = "/dimRemoveCache")
    public Response<Boolean> dimRemoveCache(@RequestParam("keyPrefix") String keyPrefix) {
        boolean flag = true;
        for (String key : igniteCacheAble.scanKeys(keyPrefix)) {
            boolean value = igniteCacheAble.delKey(key);

            if (!value) {
                flag = false;
            }
        }

        return Response.success(flag);
    }

    /************************************* COMMON OPERATION END *******************************************/

    @Resource
    private Ignite ignite;

    @GetMapping("/snapshot")
    public void snapshot(String snapshotName) {
        ignite.snapshot().createSnapshot(snapshotName).get();
    }

    @GetMapping("/restoreSnapshot")
    public void restoreSnapshot(String snapshotName) {
        ignite.destroyCaches(List.of("BUILDER",
                "builder_aspect",
                "builder_relation",
                "builder_twinning",
                "builder_twinning_version",
                "digital_system_path",
                "instance_twin",
                "builder_data_schema",
                "digital_twin_entity",
                "digital_twin_entity_relation",
                "ignite-sys-cache",
                "engineCache",
                "redisCache",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_RELATION",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_ALIAS"));

        ignite.snapshot().restoreSnapshot(snapshotName, null).get();
    }
}
