package com.zb.kl.eventrouting;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.entity.DtEvent;
import com.zb.kl.kldtskeleton.eventrouting.SubscriberReference;
import com.zb.kl.kldtskeleton.service.IEventChannel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteMessaging;
import org.apache.ignite.lang.IgniteBiPredicate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * @date 2024/4/18 16:15
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Data
@Slf4j
public class IgniteChannel implements IEventChannel {
    private final IgniteMessaging message = SpringContextUtil.getBean(Ignite.class).message(SpringContextUtil.getBean(Ignite.class).cluster().forServers());

    private final IgniteCacheAble igniteCache = SpringContextUtil.getBean(IgniteCacheAble.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Map<String, SubscribeEventPredicate> predicateMap = Maps.newHashMap();

    private final Map<String, IgniteBiPredicate<UUID, Map<Object, Object>>> topicPredicateMap = Maps.newHashMap();

    @Override
    public void sendEventToChannel(DtEvent dtEvent) throws Exception {
        Map eventData = BeanUtil.copyProperties(dtEvent, Map.class, "eventData");
        if (null != dtEvent.getEventData()) {
            eventData.put("eventData", JSONUtilities.writeJSON(dtEvent.getEventData().toJSON()));
        }

        message.sendOrdered(dtEvent.getTopic(), eventData, 3 * 1000L);
        /*Set<String> subscribeIds = igniteCache.getSet(eventUid);

        if (CollUtil.isNotEmpty(subscribeIds)) {

            for (String subscribeId : subscribeIds) {
                message.sendOrdered(subscribeId, eventData, 3 * 1000L);
            }
        }*/
    }

    @Override
    public void subscribeEvent(SubscriberReference subscriber, String eventUid, String groupId, String eventName, EventConsumer<String, String, Map<Object, Object>> consumer) throws StatusCodeException {
        String subscriberId = subscriber.generateSubscriberId(eventName);
        //Use for send event
        igniteCache.addSetValue(eventUid, subscriberId);

        IgniteBiPredicate<UUID, Map<Object, Object>> igniteBiPredicate = (uuid, msg) -> {
            consumer.apply(eventUid, groupId, msg);

            return true;
        };

        message.localListen(subscriberId, igniteBiPredicate);

        //Use for cancel subscribe
        predicateMap.put(subscriberId, SubscribeEventPredicate.builder()
                .eventId(eventUid)
                .igniteBiPredicate(igniteBiPredicate).build());
    }

    @Override
    public void cancelSubscribe(SubscriberReference subscriber) throws StatusCodeException {
        List<String> subscriberIds = subscriber.generateSubscriberIds();

        if (CollUtil.isEmpty(subscriberIds)) {
            return;
        }

        for (String subscriberId : subscriberIds) {
            SubscribeEventPredicate subscribeEventPredicate = predicateMap.get(subscriberId);

            message.stopLocalListen(subscriberId, subscribeEventPredicate.getIgniteBiPredicate());

            igniteCache.delSetValue(subscribeEventPredicate.getEventId(), subscriberId);

            predicateMap.remove(subscriberId);

            log.info("Subscriber [{}] cancel subscribe completed.", subscriberId);
        }
    }

    @Override
    public void cancelSubscribe(String topic) {
        IgniteBiPredicate<UUID, Map<Object, Object>> predicate = topicPredicateMap.get(topic);

        if (null == predicate) {
            log.error("Topic[{}] not subscribe message.", topic);

            throw CommonException.error(String.format("Topic[%s] not subscribe message.", topic));
        }

        message.stopLocalListen(topic, predicate);

        log.info("Digital twin cancel subscribe [topic={}] completed.", topic);
    }

    @Override
    public void subscribeEvent(String topic, DigitalTwin digitalTwin, EventConsumer<String, String, Map<Object, Object>> eventConsumer) {
        IgniteBiPredicate<UUID, Map<Object, Object>> predicate = new IgniteBiPredicate<>() {
            @Override
            public boolean apply(UUID uuid, Map<Object, Object> msg) {
                eventConsumer.apply(topic, topic, msg);

                return true;
            }
        };

        message.localListen(topic, predicate);

        topicPredicateMap.put(topic, predicate);

        log.info("Digital twin [twinCode={}] subscribe [topic={}] completed.", digitalTwin.getCode(), topic);
    }

    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    static class SubscribeEventPredicate {
        private String eventId;
        private IgniteBiPredicate<UUID, Map<Object, Object>> igniteBiPredicate;
    }
}