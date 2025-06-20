package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.SubscriptionDefinition;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@Slf4j
@Tag(name = "ignite缓存操作", description = "ignite缓存操作")
@RestController
@RequestMapping("/cache")
public class CacheOperationController {
    @Resource
    private IgniteCacheAble igniteCacheAble;
    @Resource
    private ObjectMapper objectMapper;

    /*************************************** STRING  START***************************************************/
    @Operation(summary = "添加String类型的缓存，value为String类型，value放到请求体中，可用于添加孪生体定义信息")
    @PostMapping(value = "/addKStrVStrCache")
    public Response<Void> addKStrVStrCache(@RequestParam("key") String key, @RequestBody String value) {
        igniteCacheAble.addValue(key, value);
        return Response.success();
    }

    @Operation(summary = "addKStrVObjectCache", description = "添加String类型的缓存，value为Object类型")
    @PostMapping(value = "/addKStrVObjectCache")
    public Response<Boolean> addKStrVObjectCache(@RequestParam("key") String key, @RequestBody Object object) {
        igniteCacheAble.addObjValue(key, object);
        return Response.success();
    }

    @Operation(summary = "addKStrVSetCache", description = "添加String类型的缓存，value为Set类型")
    @PostMapping(value = "/addKStrVSetCache")
    public Response<Boolean> addKStrVSetCache(@RequestParam("key") String key, @RequestBody Set<String> set) {
        igniteCacheAble.addObjValue(key, set);
        return Response.success();
    }

    @Operation(summary = "addKStrVJSONCache", description = "添加String类型的缓存，value为JSON类型")
    @PostMapping(value = "/addKStrVJSONCache")
    public Response<Boolean> addKStrVJSONCache(@RequestParam("key") String key, @RequestBody Map<String, Object> map) throws JsonProcessingException {
        igniteCacheAble.addValue(key, objectMapper.writeValueAsString(map));
        return Response.success();
    }
    /* ************************************ STRING  END***************************************************/

    /************************************* HASH  START***************************************************/
    @Operation(summary = "添加Hash类型的缓存，hashKey为String类型，hashValue为String类型")
    @GetMapping(value = "/addKHashVStrCache")
    public Response<Void> addKHashVStrCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestParam("hashValue") String hashValue) {
        igniteCacheAble.addHashValue(key, hashKey, hashValue);
        return Response.success();
    }

    @Operation(summary = "addKHashVObjectCache", description = "添加Hash类型的缓存，hashValue为Object类型")
    @PostMapping(value = "/addKHashVObjectCache")
    public Response<Boolean> addKHashVObjectCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Object hashValue) {
        igniteCacheAble.addHashValue(key, hashKey, hashValue);
        return Response.success();
    }

    @Operation(summary = "添加Hash类型的缓存，存储到缓存中的hashValue为Map类型，hashValue放到请求体中")
    @PostMapping(value = "/addKHashVMapCache")
    public Response<Void> addKHashVMapCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Map<String, Object> hashValue) {
        igniteCacheAble.addHashValue(key, hashKey, hashValue);

        return Response.success();
    }

    @Operation(summary = "添加Hash类型的缓存，存储到缓存中的hashValue为Json类型，hashValue放到请求体中")
    @PostMapping(value = "/addKHashVJSONCache")
    public Response<Void> addKHashVJSONCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey, @RequestBody Map<String, Object> hashValue) throws JsonProcessingException {
        igniteCacheAble.addHashValue(key, hashKey, objectMapper.writeValueAsString(hashValue));

        return Response.success();
    }

    @Operation(summary = "移除Hash缓存")
    @GetMapping(value = "/removeHashCache")
    public Response<Boolean> removeHashCache(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey) {
        boolean value = igniteCacheAble.hashDel(key, hashKey);
        return Response.success(value);
    }

    @Operation(summary = "查询HashValue缓存")
    @GetMapping(value = "/getHashValue")
    public Response<Object> getHashValue(@RequestParam("key") String key, @RequestParam("hashKey") String hashKey) {
        Object hashValue = igniteCacheAble.getHashValue(key, hashKey);

        return Response.success(hashValue);
    }
    /* ************************************ HASH  END***************************************************/

    /* ************************************ SET  START***************************************************/
    @Operation(summary = "removeSetCache", description = "removeCache")
    @GetMapping(value = "/removeSetCache/{key}/{value}")
    public Response<Object> removeSetCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheAble.delSetValue(key, value);
        return Response.success();
    }
    /* ************************************ SET  END***************************************************/

    /************************************* COMMON OPERATION START *******************************************/
    @Operation(summary = "根据key精确查询缓存，可以查询任意类型缓存")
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

    @Operation(summary = "根据key前缀模糊查询缓存，可以查询任意类型缓存")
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

    @Operation(summary = "移除缓存")
    @GetMapping(value = "/removeCache")
    public Response<Boolean> removeCache(@RequestParam("key") String key) {
        boolean value = igniteCacheAble.delKey(key);
        return Response.success(value);
    }

    @Operation(summary = "模糊匹配移除缓存，谨慎使用！！！")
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
    /************************************* COMMON OPERATION END *******************************************/

    @Operation(summary = "事件-订阅映射使用，根据key前缀模糊查询缓存，可以查询任意类型缓存")
    @GetMapping(value = "/getEventSubCacheDim")
    public Response<Object> getEventSubCacheDim(@RequestParam("keyPrefix") String keyPrefix) {
        Map<String, Object> result = Maps.newHashMap();

        for (String key : igniteCacheAble.eventSubScanKeys(keyPrefix)) {

            Object value = igniteCacheAble.eventSubGetObjValue(key);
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

    @Operation(summary = "事件-订阅映射使用，添加映射到缓存")
    @GetMapping(value = "/addEventSubCache")
    public Response<Object> addEventSubCache(@RequestParam("key") String key,
                                             @RequestParam("key1") String key1,
                                             @RequestParam("key2") String key2) {
        igniteCacheAble.addValue(key, key1, key2, new SubscriptionDefinition());
        return Response.success();
    }

    /************************************* COMMON OPERATION END *******************************************/

}
