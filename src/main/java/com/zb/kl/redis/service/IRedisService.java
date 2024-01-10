package com.zb.kl.redis.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public interface IRedisService {
    /**
     * String类型 set
     * @param key
     * @param value
     */
    void setStringValue(String key, String value);

    /**
     * String类型 get
     * @param key
     * @return
     */
    String getStringValue(String key);

    /**
     * List类型push数据
     * @param key
     * @param value
     */
    void pushToList(String key, String value);

    /**
     * List类型pop操作
     * @param key
     * @return
     */
    String popFromList(String key);

    /**
     * List类型取出一段下标的数据
     * @param key
     * @param start
     * @param end
     * @return
     */
    List<String> getListRange(String key, long start, long end);

    /**
     * List 查看列表元素个数
     * @param key
     * @return
     */
    long getListSize(String key);

    /**
     * Hash 设置某个key的某个字段值
     * @param key
     * @param field
     * @param value
     */
    void setHashField(String key, String field, String value);

    /**
     * Hash 获取某个key的某个字段的值
     * @param key
     * @param field
     * @return
     */
    String getHashField(String key, String field);

    /**
     * Hash 获取某个key的所有字段及其值
     * @param key
     * @return
     */
    Map<String, String> getAllHashFields(String key);

    /**
     * Hash 删除某个key下的一些字段
     * @param key
     * @param fields
     */
    void deleteHashField(String key, String... fields);

    /**
     * Set 向某个key添加数据
     * @param key
     * @param value
     */
    void addToSet(String key, String value);

    /**
     * Set 获取集合中的所有成员
     * @param key
     * @return
     */
    Set<String> getSetMembers(String key);

    /**
     * Set 判断 value 元素是否是集合 key 的成员
     * @param key
     * @param value
     * @return
     */
    boolean isMemberOfSet(String key, String value);

    /**
     * Set
     * @param key
     * @param value
     */
    void removeFromSet(String key, String value);

    /**
     * 删除key
     * @param key
     */
    void deleteKey(String key);

    /**
     * 设置key的过期时间
     * @param key
     * @param timeout
     * @param timeUnit
     * @return
     */
    boolean expireKey(String key, long timeout, TimeUnit timeUnit);
}
