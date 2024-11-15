package com.zb.kl.event;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.DigitalSystemCollection;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.apache.ignite.lang.IgnitePredicate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Map;
import java.util.UUID;

/**
 * @date 2024/9/5 18:12
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Component
public class EventMonitor {
    @Resource
    private Ignite ignite;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private DigitalSystemCollection digitalSystemCollection;

    /**
     * 数字系统实例初始化时机：
     *      1.服务中使用数字系统实例时，未从管理器中获取到该实例，则从缓存中获取数字系统定义信息初始化到管理器中。（懒汉式初始化可以最大程度保障资源的利用率）。
     *      2.数字系统实例在每个节点上是唯一的。
     * <p>
     * 数字系统实例更新时机：
     *      1.管理器中已有该实例，当缓存中再次存储该实例定义时，从缓存中获取该定义重新初始化放入管理器中。
     * <p>
     * 数字系统销毁时机：
     *      1.缓存中移除该实例定义，则将该实例从管理器中移除。
     * <p>
     *  缓存数据格式：
     *      Hash 结构
     * 	    key:DIGITAL:SYSTEM:[abilityCode]
     * 	    hashKey:[instanceId]
     * 	    hashValue[实例参数]
     *
     */
    @PostConstruct
    private void monitorDSDefinitionCache() {
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {
//            log.info("remote event: {} [key={}] [nodeAddress={}].", evt.name(), evt.key(), evt.eventNode().addresses());
            return Convert.toStr(evt.key()).startsWith(Constant.DIGITAL_SYSTEM);
        };

        // Subscribe to the cache events on all nodes where the cache is hosted.
        events.remoteListen((uuid, event) -> {
            String dbAbilityCode = Convert.toStr(event.key()).replace(Constant.DIGITAL_SYSTEM, "");
            Map<String, Object> newValueMap = objectMapper.convertValue(event.newValue(), new TypeReference<>() {
            });

            if (CollUtil.isNotEmpty(newValueMap)) {
                for (Map.Entry<String, Object> newValueEntry : newValueMap.entrySet()) {
                    String digitalSystemInstanceId = newValueEntry.getKey();
                    Object digitalSystemConnParamObj = newValueEntry.getValue();

                    if (digitalSystemCollection.containsKey(digitalSystemInstanceId)) {
                        DigitalSystem<?> digitalSystem = digitalSystemCollection.get(digitalSystemInstanceId);

                        Map<String, Object> originDigitalSystemConnParam = digitalSystem.getDefinition().getDigitalSystemConnParam();
                        String originDigitalSystemConnParamStr;
                        try {
                            originDigitalSystemConnParamStr = objectMapper.writeValueAsString(originDigitalSystemConnParam);
                        } catch (JsonProcessingException e) {
                            log.error("Serialize error.", e);

                            throw new RuntimeException(e);
                        }

                        if (!digitalSystemConnParamObj.toString().equals(originDigitalSystemConnParamStr)) {
                            DigitalSystem<?> digitalSystemInstance = digitalSystemCollection.initDigitalSystem(dbAbilityCode, digitalSystemConnParamObj, null);
                            digitalSystemCollection.put(digitalSystemInstanceId, digitalSystemInstance);

                            log.info("Digital system [InstanceId={}] update completed.", digitalSystemInstanceId);
                        }
                    }
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

        // Subscribe to the cache events on all nodes where the cache is hosted.
        events.remoteListen((uuid, event) -> {
            String dbAbilityCode = Convert.toStr(event.key()).replace(Constant.DIGITAL_SYSTEM, "");

            Object oldValue = event.oldValue();
            if (null == oldValue) {
                return true;
            }
            Map<String, Object> oldValueMap = objectMapper.convertValue(oldValue, new TypeReference<>() {
            });

            if (CollUtil.isNotEmpty(oldValueMap)) {
                for (Map.Entry<String, Object> oldValueEntry : oldValueMap.entrySet()) {
                    String digitalSystemInstanceId = oldValueEntry.getKey();

                    DigitalSystem<?> digitalSystem = digitalSystemCollection.remove(digitalSystemInstanceId);
                    if (null != digitalSystem) {
                        digitalSystemCollection.removeInstanceHostCache(digitalSystemInstanceId);
                    }

                    log.info("Digital system [InstanceId={}] removed completed.", digitalSystemInstanceId);
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_REMOVED);
    }

    //    @PostConstruct
    public void remoteEventsTest() {
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {
            System.out.println("remote event: " + evt.name() + ", [node=" + evt.node().addresses() + "]");

            return evt.key().equals("key");
        };

        //TODO: 当前节点filter会触发多次，但apply只会执行一次，ignite自动过滤重复事件吗
        // Subscribe to the cache events on all nodes where the cache is hosted.
        UUID uuid = events.remoteListen(new IgniteBiPredicate<UUID, CacheEvent>() {

            @Override
            public boolean apply(UUID uuid, CacheEvent e) {
                System.out.println("[node=" + e.node().addresses() + "]");

                // process the event
                System.out.println("process the event");

                return true; //continue listening
            }
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

        System.out.println("init completed.");
    }


}
