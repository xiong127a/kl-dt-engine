package com.zb.kl.eventrouting;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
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
import org.apache.ignite.cluster.ClusterGroup;
import org.apache.ignite.lang.IgniteBiPredicate;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * @date 2024/4/18 16:15
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Data
@Slf4j
public class IgniteChannel implements IEventChannel {
    private static final long SEND_TIMEOUT = 3 * 1000L;

    private final Ignite ignite = SpringContextUtil.getBean(Ignite.class);

    private final IgniteMessaging message = SpringContextUtil.getBean(Ignite.class).message(SpringContextUtil.getBean(Ignite.class).cluster().forServers());

    private final IgniteCacheAble igniteCache = SpringContextUtil.getBean(IgniteCacheAble.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Map<String, SubscribeEventPredicate> predicateMap = Maps.newHashMap();

    private final Map<String,Map <String,IgniteBiPredicate<UUID, Map<Object, Object>>>> topicPredicateMap = Maps.newHashMap();

    private ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    public void sendEventToChannel(DtEvent dtEvent) throws Exception {
        Map eventData = getDtEventMap(dtEvent);
        message.sendOrdered(dtEvent.getTopic(), eventData, SEND_TIMEOUT);
        log.info("Send event message[{}] to Topic[{}]", JSONObject.toJSONString(eventData), dtEvent.getTopic());
    }

    public Map getDtEventMap(DtEvent dtEvent) throws Exception {
        Map eventData = BeanUtil.copyProperties(dtEvent, Map.class, "eventData");
        if (null != dtEvent.getEventData()) {
            eventData.put("eventData", JSONUtilities.writeJSON(dtEvent.getEventData().toJSON()));
        }
        return eventData;
    }

    @Override
    public void sendEventToChannel(DtEvent dtEvent, ClusterGroup clusterGroup) throws Exception {

        if(clusterGroup == null){

            sendEventToChannel(dtEvent);
            return;
        }

        IgniteMessaging assignMessage = ignite.message(clusterGroup);
        if(assignMessage == null){

            assignMessage = message;
        }
        IgniteMessaging finalAssignMessage = assignMessage;

        executorService.execute(() -> {
            try {
                finalAssignMessage.sendOrdered(dtEvent.getTopic(), getDtEventMap(dtEvent), SEND_TIMEOUT);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        executorService.shutdown();
        try {
            // 等待指定时间内完成任务（例如：等待5秒）
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow(); // 超时后强行终止
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow(); // 如果当前线程被中断，则强行终止
        }

        log.info("Send event message[{}] to Topic[{}]", JSONObject.toJSONString(getDtEventMap(dtEvent)), dtEvent.getTopic());
    }

    // discard 数字模型上的订阅逻辑废弃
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

    // discard 数字模型上的订阅逻辑废弃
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
    public void cancelSubscribe(String topic,DigitalTwin digitalTwin) {
        Map<String, IgniteBiPredicate<UUID, Map<Object, Object>>> map = topicPredicateMap.get(topic);

        if (map == null){
            log.error("Topic[{}] not subscribe message.", topic);
            return;
        }
        IgniteBiPredicate<UUID, Map<Object, Object>> predicate = map.get(String.valueOf(System.identityHashCode(digitalTwin)));
        if (null == predicate) {
            log.error("Topic[{}] not subscribe message.", topic);
            return;
        }

        message.stopLocalListen(topic, predicate);

        log.info("Digital twin cancel subscribe [topic={}] completed.", topic);
    }

    @Override
    public void subscribeEvent(String topic, DigitalTwin digitalTwin, EventConsumer<String, String, Map<Object, Object>> eventConsumer) {
        IgniteBiPredicate<UUID, Map<Object, Object>> predicate = (uuid, msg) -> {
            eventConsumer.apply(topic, topic, msg);

            return true;
        };

        message.localListen(topic, predicate);

        Map<String, IgniteBiPredicate<UUID, Map<Object, Object>>> map = topicPredicateMap.get(topic);
        if (map != null){
            map.put(String.valueOf(System.identityHashCode(digitalTwin)), predicate);
        }else {
            map = Maps.newHashMap();
            map.put(String.valueOf(System.identityHashCode(digitalTwin)), predicate);
        }
        topicPredicateMap.put(topic, map);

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
