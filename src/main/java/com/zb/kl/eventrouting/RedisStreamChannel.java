//package com.zb.kl.eventrouting;
//
//import cn.hutool.core.bean.BeanUtil;
//import cn.hutool.core.collection.CollUtil;
//import com.google.common.collect.Lists;
//import com.google.common.collect.Maps;
//import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
//import com.zb.kl.kldtcommons.utils.RedisUtil;
//import com.zb.kl.kldtmetadata.utils.JSONUtilities;
//import com.zb.kl.kldtskeleton.entity.DtEvent;
//import com.zb.kl.kldtskeleton.eventrouting.SubscriberReference;
//import com.zb.kl.kldtskeleton.service.IEventChannel;
//import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
//import com.zb.kl.kldtskeleton.utils.ThreadPoolUtil;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.ignite.cluster.ClusterGroup;
//import org.springframework.data.redis.connection.stream.Consumer;
//import org.springframework.data.redis.connection.stream.MapRecord;
//import org.springframework.data.redis.connection.stream.ReadOffset;
//import org.springframework.data.redis.connection.stream.StreamOffset;
//import reactor.core.Disposable;
//import reactor.core.publisher.Flux;
//
//import java.util.List;
//import java.util.Map;
//
///**
// * @date 2024/4/18 16:15
// * @author chenghuikang
// * @version 1.0
// * @description
// **/
//
//@Slf4j
//public class RedisStreamChannel implements IEventChannel {
//    ThreadPoolUtil threadPoolUtil;
//
//    private static final Map<String, List<Disposable>> DISPOSABLE_MAP = Maps.newHashMap();
//
//    public RedisStreamChannel() {
//        this.threadPoolUtil = new ThreadPoolUtil();
//    }
//
//    @Override
//    public void sendEventToChannel(DtEvent dtEvent) throws Exception {
//        Map eventData = BeanUtil.copyProperties(dtEvent, Map.class, "eventData");
//        if (null != dtEvent.getEventData()) {
//            eventData.put("eventData", JSONUtilities.writeJSON(dtEvent.getEventData().toJSON()));
//        }
//
//        RedisUtil.addStream(dtEvent.getEventUid(false), eventData);
//    }
//
//    @Override
//    public void sendEventToChannel(DtEvent dtEvent, ClusterGroup clusterGroup) throws Exception {
//
//    }
//
//    @Override
//    public void subscribeEvent(SubscriberReference subscriber, String eventUid, String groupId, String eventName, EventConsumer<String, String, Map<Object, Object>> consumer) throws StatusCodeException {
//        if (!checkConsumerGroupExists(eventUid, groupId)) {
//            createConsumerGroup(eventUid, groupId);
//        }
//
//        Flux<MapRecord<String, Object, Object>> recordFlux = RedisUtil.getStreamReceiver()
//                .receiveAutoAck(Consumer.from(groupId, "consumer"), StreamOffset.create(eventUid, ReadOffset.from(">")));
//
//        Disposable disposable = recordFlux.subscribe(message -> {
//            threadPoolUtil.myThreadPoll().execute(() -> {
//                try {
//                    consumer.apply(eventUid, groupId, message.getValue());
//                } catch (Exception e) {
//                    log.error("consumer.apply异常,e={}", e);
//                }
//            });
//
//        }, error -> {
//            log.error("Subscribe message from redis stream occur error.", error);
//        });
//
//        try {
//            //To fit ignite
////            List<Disposable> disposables = DISPOSABLE_MAP.computeIfAbsent(subscriber.generateSubscriberId(), l -> Lists.newArrayList());
//            List<Disposable> disposables = DISPOSABLE_MAP.computeIfAbsent(subscriber.generateSubscriberId(eventName), l -> Lists.newArrayList());
//            disposables.add(disposable);
//        } catch (Exception e) {
//            throw new RuntimeException(e);
//        }
//    }
//
//    //TODO consumeGroup not remove still
//    @Override
//    public void cancelSubscribe(SubscriberReference subscriber) throws StatusCodeException {
//        List<String> subscriberIds = subscriber.generateSubscriberIds();
//        for (String subscriberId : subscriberIds) {
//            List<Disposable> disposables = DISPOSABLE_MAP.remove(subscriberId);
//
//            if (CollUtil.isNotEmpty(disposables)) {
//
//                for (Disposable disposable : disposables) {
//                    disposable.dispose();
//                }
//
//                log.info("Subscriber [{}] cancel subscribe completed.", subscriberId);
//            }
//        }
//
//        //To fit ignite
//        /*String subscriberId = subscriber.generateSubscriberId();
//        List<Disposable> disposables = DISPOSABLE_MAP.remove(subscriberId);
//
//        if (CollUtil.isNotEmpty(disposables)) {
//
//            for (Disposable disposable : disposables) {
//                disposable.dispose();
//            }
//
//            log.info("Subscriber [{}] cancel subscribe completed.", subscriberId);
//        }*/
//    }
//
//    @Override
//    public void cancelSubscribe(String topic) {
//
//    }
//
//    @Override
//    public void subscribeEvent(String topic, DigitalTwin digitalTwin, EventConsumer<String, String, Map<Object, Object>> eventConsumer) {
//
//    }
//
//    private boolean checkConsumerGroupExists(String streamKey, String groupName) {
//        // 使用 RedisTemplate 来检查消费者组是否存在
//        if (!RedisUtil.hasKey(streamKey)) {
//            RedisUtil.getRedisTemplate().opsForStream().createGroup(streamKey, "example-group");
//
//            return false;
//        }
//
//        return RedisUtil.getRedisTemplate().opsForStream().groups(streamKey).stream().anyMatch(xInfoGroup -> groupName.equals(xInfoGroup.groupName()));
//    }
//
//    private void createConsumerGroup(String streamKey, String groupName) {
//        RedisUtil.getRedisTemplate().opsForStream().createGroup(streamKey, groupName);
//    }
//}