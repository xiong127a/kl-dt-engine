package com.zb.kl.util;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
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

    private final Ignite ignite;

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
        this.stringCacheObjectValue = ignite.getOrCreateCache("engineCache");
        this.stringCache = ignite.getOrCreateCache("engineCache");
        this.setCache = ignite.getOrCreateCache("engineCache");
        this.hashMapIgniteCache = ignite.getOrCreateCache("engineCache");
        this.ignite = ignite;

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
            log.error("Ignite cache key [{}] is null.", key);

            throw CommonException.error(String.format("Set key [%s] is null.", key));
        }

        if (cacheSet.isEmpty()) {
            log.error("Ignite cache set key [{}] is blank.", key);

            throw CommonException.error(String.format("Set key [%s] is blank.", key));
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
        hashMapIgniteCache.putIfAbsent(key, map);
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
            log.error("Ignite cache key [{}] is null.", key);

            return false;
        }

        if (!map.containsKey(hashKey)) {
            log.error("Ignite cache don't contain key [{}] hashKey [{}]", key, hashKey);

            throw CommonException.error(String.format("Ignite cache don't contain key [%s] hashKey [%s]", key, hashKey));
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

    @Override
    public Ignite getIgnite() {
        return ignite;
    }

}

