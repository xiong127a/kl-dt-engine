package com.zb.kl.test;

import com.zb.kl.KlDtEngineApplication;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.apache.ignite.lang.IgnitePredicate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import java.util.UUID;

/**
 * @date 2024/7/31 17:48
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@SpringBootTest(classes = KlDtEngineApplication.class)
@RunWith(SpringRunner.class)
public class IgniteEventsUnitTest {
    @Resource
    private Ignite ignite;
    
    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Test
    public void events() {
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
                System.out.println("process the event");

                return true; //continue listening
            }
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);


        igniteCacheAble.addValue("key", "value");
    }
}
