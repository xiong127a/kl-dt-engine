package com.zb.kl.eventrouting;

import cn.hutool.core.bean.BeanUtil;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.entity.DtEvent;
import com.zb.kl.kldtskeleton.eventrouting.SubscriberReference;
import com.zb.kl.kldtskeleton.service.IEventChannel;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.apache.ignite.lang.IgnitePredicate;

import java.io.Serial;
import java.util.Map;
import java.util.UUID;

/**
 * @date 2024/4/18 16:15
 * @author chenghuikang
 * @version 1.0
 * @description
 **/


@Slf4j
public class IgniteChannel implements IEventChannel {
    private static final Map<String, UUID> subscribeUidMap = Maps.newHashMap();

    private final Ignite ignite = SpringContextUtil.getBean(Ignite.class);

    private final IgniteCacheAble igniteCacheAble = SpringContextUtil.getBean(IgniteCacheAble.class);

    @Override
    public void sendEventToChannel(DtEvent dtEvent) throws Exception {
        Map eventData = BeanUtil.copyProperties(dtEvent, Map.class, "eventData");
        if (null != dtEvent.getEventData()) {
            eventData.put("eventData", JSONUtilities.writeJSON(dtEvent.getEventData().toJSON()));
        }

        igniteCacheAble.addObjValue(dtEvent.getEventUid(false), eventData);
    }

    @Override
    public void subscribeEvent(SubscriberReference subscriber, String eventUid, String groupId, EventConsumer<String, String, Map<Object, Object>> consumer) throws StatusCodeException {
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {

            if (eventUid.equals(evt.key()) && evt.node().isLocal()) {
                log.warn("Aspect name : [{}] subscribe eventUid [{}] successful.", subscriber.getName(), eventUid);

                return true;
            }

            return false;
        };

        // Subscribe to the cache events on all nodes where the cache is hosted.
        UUID uuid = events.remoteListen(new IgniteBiPredicate<>() {
            @Serial
            private static final long serialVersionUID = 8711010908693989142L;

            @Override
            public boolean apply(UUID uuid, CacheEvent e) {
                Object newValue = e.newValue();

                // process the event
                consumer.apply(eventUid, groupId, (Map<Object, Object>) newValue);

                return true; //continue listening
            }
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

        subscribeUidMap.put(subscriber.generateSubscriberId(), uuid);
    }

    @Override
    public void cancelSubscribe(SubscriberReference subscriber) throws StatusCodeException {
        IgniteEvents events = ignite.events();

        String subscriberId = subscriber.generateSubscriberId();
        UUID subscribeUid = subscribeUidMap.remove(subscriberId);

        if (null != subscribeUid) {
            events.stopRemoteListen(subscribeUid);

            log.info("Subscriber [{}] cancel subscribe completed.", subscriberId);
        }
    }
}