package com.zb.kl.redis.service.impl;

import com.zb.kl.redis.service.IRedisService;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;


@Service
public class RedisServiceImpl implements IRedisService {
    @Resource
    private RedisTemplate<String, String> redisTemplate;

    /**
     * String类型 set
     * @param key
     * @param value
     */
    @Override
    public void setStringValue(String key, String value) {
        ValueOperations<String, String> ops = redisTemplate.opsForValue();
        ops.set(key, value);
    }

    /**
     * String类型 get
     * @param key
     * @return
     */
    @Override
    public String getStringValue(String key) {
        ValueOperations<String, String> ops = redisTemplate.opsForValue();
        return ops.get(key);
    }

    /**
     * List类型push数据
     * @param key
     * @param value
     */
    @Override
    public void pushToList(String key, String value) {
        ListOperations<String, String> ops = redisTemplate.opsForList();
        ops.rightPush(key, value);
    }

    /**
     * List类型pop操作
     * @param key
     * @return
     */
    @Override
    public String popFromList(String key) {
        ListOperations<String, String> ops = redisTemplate.opsForList();
        return ops.leftPop(key);
    }

    /**
     * List类型取出一段下标的数据
     * @param key
     * @param start
     * @param end
     * @return
     */
    @Override
    public List<String> getListRange(String key, long start, long end) {
        ListOperations<String, String> ops = redisTemplate.opsForList();
        return ops.range(key, start, end);
    }

    /**
     * List 查看列表元素个数
     * @param key
     * @return
     */
    @Override
    public long getListSize(String key) {
        ListOperations<String, String> ops = redisTemplate.opsForList();
        return ops.size(key);
    }

    /**
     * Hash 设置某个key的某个字段值
     * @param key
     * @param field
     * @param value
     */
    @Override
    public void setHashField(String key, String field, String value) {
        HashOperations<String, String, String> ops = redisTemplate.opsForHash();
        ops.put(key, field, value);
    }

    /**
     * Hash 获取某个key的某个字段的值
     * @param key
     * @param field
     * @return
     */
    @Override
    public String getHashField(String key, String field) {
        HashOperations<String, String, String> ops = redisTemplate.opsForHash();
        return ops.get(key, field);
    }

    /**
     * Hash 获取某个key的所有字段及其值
     * @param key
     * @return
     */
    @Override
    public Map<String, String> getAllHashFields(String key) {
        HashOperations<String, String, String> ops = redisTemplate.opsForHash();
        return ops.entries(key);
    }

    /**
     * Hash 删除某个key下的一些字段
     * @param key
     * @param fields
     */
    @Override
    public void deleteHashField(String key, String... fields) {
        HashOperations<String, String, String> ops = redisTemplate.opsForHash();
        ops.delete(key, fields);
    }

    /**
     * Set 向某个key添加数据
     * @param key
     * @param value
     */
    @Override
    public void addToSet(String key, String value) {
        SetOperations<String, String> ops = redisTemplate.opsForSet();
        ops.add(key, value);
    }

    /**
     * Set 获取集合中的所有成员
     * @param key
     * @return
     */
    @Override
    public Set<String> getSetMembers(String key) {
        SetOperations<String, String> ops = redisTemplate.opsForSet();
        return ops.members(key);
    }

    /**
     * Set 判断 value 元素是否是集合 key 的成员
     * @param key
     * @param value
     * @return
     */
    @Override
    public boolean isMemberOfSet(String key, String value) {
        SetOperations<String, String> ops = redisTemplate.opsForSet();
        return ops.isMember(key, value);
    }

    /**
     * Set
     * @param key
     * @param value
     */
    @Override
    public void removeFromSet(String key, String value) {
        SetOperations<String, String> ops = redisTemplate.opsForSet();
        ops.remove(key, value);
    }

    /**
     * 删除key
     * @param key
     */
    @Override
    public void deleteKey(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 设置key的过期时间
     * @param key
     * @param timeout
     * @param timeUnit
     * @return
     */
    @Override
    public boolean expireKey(String key, long timeout, TimeUnit timeUnit) {
        return redisTemplate.expire(key, timeout, timeUnit);
    }
}
