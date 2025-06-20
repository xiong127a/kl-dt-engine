package com.zb.kl.util;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.zb.kl.kldtmetadata.metadata.SubscriptionDefinition;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteCache;
import org.apache.ignite.cache.query.QueryCursor;
import org.apache.ignite.cache.query.ScanQuery;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.springframework.stereotype.Component;

import javax.cache.Cache;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class IgniteCacheUtil2 implements IgniteCacheAble {
    private static final String keyPrefix = "##";

    @Override
    public boolean delKey(String key) {
        stringCache.remove(key);

        return true;
    }

    @Override
    public boolean containKey(String key) {
        return stringCache.containsKey(key);
    }

    @Override
    public void delPrefix(String keyPrefix) {
        Set<String> keys = scanKeys(keyPrefix);

        for (String key : keys) {
            delKey(key);
        }
    }

    @Override
    public Set<String> scanKeys(String keyPrefix) {
        Set<String> result = Sets.newHashSet();

        IgniteBiPredicate<String, Object> igniteBiPredicate = (o, o2) -> o.startsWith(keyPrefix);

        try (QueryCursor<Cache.Entry<String, Object>> cursor = stringCache.query(new ScanQuery<>(igniteBiPredicate))) {
            cursor.forEach(stringStringEntry -> result.add(stringStringEntry.getKey()));
        }

        return result;
    }

    /**
     * String
     */
    private final IgniteCache<String, String> stringCache;

    public IgniteCacheUtil2(Ignite ignite) {
        this.stringCacheObjectValue = ignite.cache("engineCache");
        this.stringCache = ignite.cache("engineCache");
        this.setCache = ignite.cache("engineCache");
        this.hashMapIgniteCache = ignite.cache("engineCache");
        this.nonPersistentIgniteInstance = ignite.cache("inMemoryCache");
    }

    @Override
    public void addValue(String key, String value) {
        stringCache.put(key, value);
    }

    @Override
    public String getString(String key) {
        return stringCache.get(key);
    }

    /**
     * set
     */
    private final IgniteCache<String, Set> setCache;

    @Override
    public <V> void addSet(String key, Set<V> value) {
        setCache.put(key, value);
    }

    @Override
    public final <V> void addSetValue(String key, V value) {
        Set<V> set = setCache.getAndPutIfAbsent(key, Sets.newHashSet());

        if (null == set) {
            set = setCache.get(key);
        }

        set.add(value);

        setCache.put(key, set);
    }

    @Override
    public <V> Set<V> getSet(String key) {
        return setCache.get(key);
    }

    @Override
    public <V> boolean isMember(String key, V value) {
        if (!setCache.containsKey(key)) {
            return false;
        }

        Set<V> cacheSet = setCache.get(key);

        return cacheSet.contains(value);
    }

    @Override
    public <V> void delSetValue(String key, V value) {
        Set<V> cacheSet = setCache.get(key);

        if (null == cacheSet) {
            log.warn("Set cache key [{}}] is null.", key);

            return;
        }

        if (cacheSet.isEmpty()) {
            log.warn("Set cache set key [{}] is blank.", key);

            return;
        }

        cacheSet.remove(value);

        if (cacheSet.isEmpty()) {
            setCache.remove(key);
        } else {
            setCache.put(key, cacheSet);
        }
    }

    /**
     * hash
     */
    private final IgniteCache<String, Map> hashMapIgniteCache;

    @Override
    public boolean containKey(String key, String hashKey) {
        return null != getHashValue(key, hashKey);
    }

    @Override
    public <K, V> void addHashValue(String key, K hashKey, V hashValue) {
        Map<K, V> map = hashMapIgniteCache.getAndPutIfAbsent(key, Maps.newHashMap());

        if (null == map) {
            map = hashMapIgniteCache.get(key);
        }

        map.put(hashKey, hashValue);
        hashMapIgniteCache.put(key, map);
    }

    @Override
    public <K, V> V getHashValue(String key, K hashKey) {
        Map<K, V> map = hashMapIgniteCache.get(key);

        if (null != map) {
            return map.get(hashKey);
        }

        return null;
    }

    @Override
    public <K, V> Map<K, V> getHashEntries(String key) {
        return hashMapIgniteCache.get(key);
    }

    @Override
    public <K, V> Set<K> getHashKeys(String key) {
        Set<K> result = Sets.newHashSet();

        Map<K, V> map = hashMapIgniteCache.get(key);
        if (null != map) {
            result.addAll(map.keySet());
        }

        return result;
    }

    @Override
    public <K, V> void put(String key, Map<K, V> map) {
        hashMapIgniteCache.put(key, map);
    }

    @Override
    public <K> boolean hasHashKey(String key, K hashKey) {
        if (!hashMapIgniteCache.containsKey(key)) {
            return false;
        }

        return hashMapIgniteCache.get(key).containsKey(hashKey);
    }

    @Override
    public <K, V> boolean hashDel(String key, K hashKey) {
        Map<K, V> map = hashMapIgniteCache.get(key);

        if (null == map) {
            log.warn("Ignite cache key [{}] is null.", key);

            return false;
        }

        if (!map.containsKey(hashKey)) {
            log.warn("Ignite cache don't contain key [{}] hashKey [{}]", key, hashKey);

            return false;
        }

        map.remove(hashKey);

        if (map.isEmpty()) {
            hashMapIgniteCache.remove(key);
        } else {
            hashMapIgniteCache.put(key, map);
        }

        return true;
    }

    /**
     * primitive
     */
    private final IgniteCache<String, Object> stringCacheObjectValue;

    @Override
    public void addObjValue(String key, Object value) {
        stringCacheObjectValue.put(key, value);
    }

    @Override
    public Object getObjValue(String key) {
        return stringCacheObjectValue.get(key);
    }

    // =============== 特殊方法 不适用其他业务 ==================

    private IgniteCache<String, Map> nonPersistentIgniteInstance;

    @Override
    public <K1> void addValue(String key, K1 key1, SubscriptionDefinition subscription) {
        key = keyPrefix + key;
        Map<K1, Set<SubscriptionDefinition>> map = nonPersistentIgniteInstance.getAndPutIfAbsent(key, Maps.newHashMap());

        if (null == map) {
            map = nonPersistentIgniteInstance.get(key);

            map.put(key1, Sets.newHashSet(Lists.newArrayList(subscription)));
            nonPersistentIgniteInstance.put(key, map);
        } else if (!map.containsKey(key1)) {
            map.put(key1, Sets.newHashSet(Lists.newArrayList(subscription)));
            nonPersistentIgniteInstance.put(key, map);
        } else {
            Set<SubscriptionDefinition> vs = map.get(key1);
            if (null == vs) {
                map.put(key1, Sets.newHashSet(Lists.newArrayList(subscription)));
            } else {
                vs.stream().filter(subscriptionDefinition -> subscriptionDefinition.getCode().equals(subscription.getCode())).findAny().ifPresent(vs::remove);
                vs.add(subscription);
            }
            nonPersistentIgniteInstance.put(key, map);
        }
    }

    @Override
    public <K1, V> Set<V> getValue(String key) {
        key = keyPrefix + key;
        Map<K1, Set<V>> map = nonPersistentIgniteInstance.get(key);
        if (map == null || map.isEmpty()) {
            return null;
        } else {
            Set<V> set = Sets.newHashSet();
            for (Set<V> value : map.values()) {
                set.addAll(value);
            }
            return set;
        }
    }

    @Override
    public <K1> boolean delKey(String key, K1 key1) {
        key = keyPrefix + key;
        Map<K1, Set<?>> map = nonPersistentIgniteInstance.get(key);

        if (null == map) {
            log.warn("Ignite cache key [{}] is null.", key);

            return false;
        }

        if (!map.containsKey(key1)) {
            log.warn("Ignite cache don't contain key [{}] hashKey [{}]", key, key1);

            return false;
        }

        map.remove(key1);

        if (map.isEmpty()) {
            nonPersistentIgniteInstance.remove(key);
        } else {
            nonPersistentIgniteInstance.put(key, map);
        }

        return true;
    }


    @Override
    public <K1, K2> void addValue(String key, K1 key1, K2 key2, SubscriptionDefinition subscription) {
        Map<K1, Map<K2, Set<SubscriptionDefinition>>> map = nonPersistentIgniteInstance.getAndPutIfAbsent(key, Maps.newHashMap());

        if (null == map) {
            map = nonPersistentIgniteInstance.get(key);

            Map<K2, Set<SubscriptionDefinition>> innerMap = Maps.newHashMap();
            innerMap.put(key2, Sets.newHashSet(Lists.newArrayList(subscription)));
            map.put(key1, innerMap);
            nonPersistentIgniteInstance.put(key, map);
        } else if (!map.containsKey(key1)) {
            Map<K2, Set<SubscriptionDefinition>> innerMap = Maps.newHashMap();
            innerMap.put(key2, Sets.newHashSet(Lists.newArrayList(subscription)));
            map.put(key1, innerMap);
            nonPersistentIgniteInstance.put(key, map);
        } else if (!map.get(key1).containsKey(key2)) {
            map.get(key1).put(key2, Sets.newHashSet(Lists.newArrayList(subscription)));
            nonPersistentIgniteInstance.put(key, map);
        } else {
            Set<SubscriptionDefinition> v = map.get(key1).get(key2);
            if (v == null) {
                v = Sets.newHashSet();
                v.add(subscription);
                map.get(key1).put(key2, v);
            } else {
                v.stream().filter(v1 -> v1.getCode().equals(subscription.getCode())).findAny().ifPresent(v::remove);
                v.add(subscription);
            }

            nonPersistentIgniteInstance.put(key, map);
        }
    }

    @Override
    public <K1, K2, V> Set<V> getValue(String key, K1 key1) {
        Map<K1, Map<K2, Set<V>>> map = nonPersistentIgniteInstance.get(key);
        if (map == null || !map.containsKey(key1)) {
            return null;
        } else {
            Set<V> set = Sets.newHashSet();
            map.get(key1).values().forEach(set::addAll);

            return set;
        }
    }

    @Override
    public <K1, K2> boolean delKey(String key, K1 key1, K2 key2) {
        Map<K1, Map<K2, Set<?>>> map = nonPersistentIgniteInstance.get(key);

        if (null == map) {
            log.warn("Ignite cache key [{}] is null.", key);

            return false;
        }

        if (!map.containsKey(key1)) {
            log.warn("Ignite cache don't contain key [{}] hashKey [{}]", key, key1);

            return false;
        }

        if (!map.get(key1).containsKey(key2)) {
            log.warn("Ignite cache don't contain key [{}] hashKey [{}] hashKey2 [{}]", key, key1, key2);
            return false;
        }
        // Map<孪生体实例地址，孪生体订阅者列表>
        Map<K2, Set<?>> k2ListMap = map.get(key1);
        if (null == k2ListMap || k2ListMap.isEmpty()) {
            map.remove(key1);
            if (map.isEmpty()) {
                nonPersistentIgniteInstance.remove(key);
                return true;
            }
        } else {
            k2ListMap.remove(key2);
            if (k2ListMap.isEmpty()) {
                nonPersistentIgniteInstance.remove(key);
                return true;
            }
        }
        nonPersistentIgniteInstance.put(key, map);

        return true;
    }

    @Override
    public Set<String> eventSubScanKeys(String keyPrefix) {
        Set<String> result = Sets.newHashSet();

        IgniteBiPredicate<String, Object> igniteBiPredicate = (o, o2) -> o.startsWith(keyPrefix);

        try (QueryCursor<Cache.Entry<String, Object>> cursor = nonPersistentIgniteInstance.query(new ScanQuery<>(igniteBiPredicate))) {
            cursor.forEach(stringStringEntry -> result.add(stringStringEntry.getKey()));
        }catch (Exception e){
            log.error("eventSubScanKeys error", e);
            throw e;
        }

        return result;
    }

    @Override
    public Object eventSubGetObjValue(String key) {
        return nonPersistentIgniteInstance.get(key);
    }

    // =============== 特殊方法 不适用其他业务 ==================
}

