package com.zb.kl.ignite;

import com.zb.kl.TestApplication;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.apache.ignite.lang.IgnitePredicate;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.UUID;

/**
 * @date 2024/7/31 17:48
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class IgniteEventsUnitTest extends TestApplication {
    @Resource
    private Ignite ignite;
    
    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Test
    public void localEvents() {
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {
            System.out.println("remote event: " + evt.name());

            return evt.key().equals("key");
        };

        // Subscribe to the cache events on all nodes where the cache is hosted.
        UUID uuid = events.remoteListen(new IgniteBiPredicate<UUID, CacheEvent>() {

            @Override
            public boolean apply(UUID uuid, CacheEvent e) {

                System.out.println(e.oldValue().toString().equals(e.newValue().toString()));

                // process the event
                System.out.println("process the event");

                return true; //continue listening
            }
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

        igniteCacheAble.addHashValue("key","hashKey","newValue");
    }

    @Test
    public void remoteEvents(){
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {
            System.out.println("remote event: " + evt.name());
            return true;
        };

        // Subscribe to the cache events on all nodes where the cache is hosted.
        UUID uuid = events.remoteListen(new IgniteBiPredicate<UUID, CacheEvent>() {

            @Override
            public boolean apply(UUID uuid, CacheEvent e) {

                // process the event

                return true; //continue listening
            }
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

    }
}
