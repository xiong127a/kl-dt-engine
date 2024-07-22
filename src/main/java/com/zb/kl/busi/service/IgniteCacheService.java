package com.zb.kl.busi.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteCache;
import org.apache.ignite.cache.CacheMode;
import org.apache.ignite.cache.CacheWriteSynchronizationMode;
import org.apache.ignite.configuration.CacheConfiguration;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class IgniteCacheService {

    private IgniteCache<Object, Object> cache;

    public IgniteCacheService(Ignite ignite) {
        this.cache = ignite.getOrCreateCache("engineCache");
    }

    public void put(String key, String value) {
        cache.put(key, value);
    }

    public Object get(String key) {
        Object obj = null;
        try {
            obj = cache.get(key);
        } catch (Exception e) {
            //log.error("IgniteCacheService.get异常,e={}", e);
        }
        return obj;
    }

    /**
     * Ignite缓存配置
     * @return
     */
    private CacheConfiguration<Object, Object> getCacheConfiguration() {
        return new CacheConfiguration<>("engineCache")
                // 设置数据区域名称为"engineDataRegion"。这指定缓存数据将被存储在名为"engineDataRegion"的数据区域中。
                .setDataRegionName("engine")
                // 设置缓存模式为分区模式。在这种模式下，数据被分割成多个分区，每个分区可以被存储在不同的节点上。
                .setCacheMode(CacheMode.PARTITIONED)
                // 设置缓存备份的数量为1。这意味着除了主要节点外，还会在另一个节点上存储缓存数据的副本，以提高数据的可靠性。
                .setBackups(1)
                // 设置写入同步模式为仅主节点同步。这意味着写入操作只会在缓存的主节点上同步，以提高写入性能。
                .setWriteSynchronizationMode(CacheWriteSynchronizationMode.PRIMARY_SYNC);
    }
    
}

