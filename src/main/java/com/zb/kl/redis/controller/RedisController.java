package com.zb.kl.redis.controller;

import com.zb.kl.common.Response;
import com.zb.kl.redis.service.IRedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/redis")
public class RedisController {

    @Autowired
    private IRedisService redisService;

    /**
     * String类型 set
     * @param key
     * @param value
     */
    @GetMapping("setStringValue")
    public Response<Boolean> setStringValue(String key, String value) {
        redisService.setStringValue(key, value);
        return Response.buildSuccess(true);
    }

    /**
     * String类型 get
     * @param key
     * @return
     */
    @GetMapping("getStringValue")
    public Response<String> getStringValue(String key) {
        return Response.buildSuccess(redisService.getStringValue(key));
    }

    /**
     * List类型push数据
     * @param key
     * @param value
     */
    @GetMapping("pushToList")
    public Response<Boolean> pushToList(String key, String value) {
        redisService.pushToList(key, value);
        return Response.buildSuccess(true);
    }

    /**
     * List类型pop操作
     * @param key
     * @return
     */
    @GetMapping("popFromList")
    public Response<String> popFromList(String key) {
        return Response.buildSuccess(redisService.popFromList(key));
    }

    /**
     * List类型取出一段下标的数据
     * @param key
     * @param start
     * @param end
     * @return
     */
    @GetMapping("getListRange")
    public Response<List<String>> getListRange(String key, long start, long end) {
        return Response.buildSuccess(redisService.getListRange(key, start, end));
    }

    /**
     * List 查看列表元素个数
     * @param key
     * @return
     */
    @GetMapping("getListSize")
    public Response<Long> getListSize(String key) {
        return Response.buildSuccess(redisService.getListSize(key));
    }

    /**
     * Hash 设置某个key的某个字段值
     * @param key
     * @param field
     * @param value
     */
    @GetMapping("setHashField")
    public Response<Boolean> setHashField(String key, String field, String value) {
        redisService.setHashField(key, field, value);
        return Response.buildSuccess(true);
    }

    /**
     * Hash 获取某个key的某个字段的值
     * @param key
     * @param field
     * @return
     */
    @GetMapping("getHashField")
    public Response<String> getHashField(String key, String field) {
        return Response.buildSuccess(redisService.getHashField(key, field));
    }

    /**
     * Hash 获取某个key的所有字段及其值
     * @param key
     * @return
     */
    @GetMapping("getAllHashFields")
    public Response<Map<String, String>> getAllHashFields(String key) {
        return Response.buildSuccess(redisService.getAllHashFields(key));
    }

    /**
     * Hash 删除某个key下的一些字段
     * @param key
     * @param fields
     */
    @GetMapping("deleteHashField")
    public Response<Boolean> deleteHashField(String key, String... fields) {
        redisService.deleteHashField(key, fields);
        return Response.buildSuccess(true);
    }

    /**
     * Set 向某个key添加数据
     * @param key
     * @param value
     */
    @GetMapping("addToSet")
    public Response<Boolean> addToSet(String key, String value) {
        redisService.addToSet(key, value);
        return Response.buildSuccess(true);
    }

    /**
     * Set 获取集合中的所有成员
     * @param key
     * @return
     */
    @GetMapping("getSetMembers")
    public Response<Set<String>> getSetMembers(String key) {
        return Response.buildSuccess(redisService.getSetMembers(key));
    }

    /**
     * Set 判断 value 元素是否是集合 key 的成员
     * @param key
     * @param value
     * @return
     */
    @GetMapping("isMemberOfSet")
    public Response<Boolean> isMemberOfSet(String key, String value) {
        return Response.buildSuccess(redisService.isMemberOfSet(key, value));
    }

    /**
     * Set 移除某个key下的元素
     * @param key
     * @param value
     */
    @GetMapping("removeFromSet")
    public Response<Boolean> removeFromSet(String key, String value) {
        redisService.removeFromSet(key, value);
        return Response.buildSuccess(true);
    }

    /**
     * 删除key
     * @param key
     */
    @GetMapping("deleteKey")
    public Response<Boolean> deleteKey(String key) {
        redisService.deleteKey(key);
        return Response.buildSuccess(true);
    }

    /**
     * 设置key的过期时间
     * @param key
     * @param timeout 单位秒
     * @return
     */
    @GetMapping("expireKey")
    public Response<Boolean> expireKey(String key, long timeout) {
        redisService.expireKey(key, timeout, TimeUnit.SECONDS);
        return Response.buildSuccess(true);
    }
}
