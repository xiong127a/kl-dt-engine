package com.zb.kl.event;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.DigitalSystemCollection;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgnitePredicate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Map;

/**
 * @date 2024/9/5 18:12
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Component
public class EventMonitor {
    @Resource
    private Ignite ignite;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private DigitalSystemCollection digitalSystemCollection;

//    @PostConstruct
    private void monitorDSDefinitionCache() {
        IgniteEvents events = ignite.events();

        IgnitePredicate<CacheEvent> filter = evt -> {
            System.out.println("remote event: " + evt.name());
            return Convert.toStr(evt.key()).startsWith(Constant.DIGITAL_SYSTEM);
        };

        // Subscribe to the cache events on all nodes where the cache is hosted.
        events.remoteListen((uuid, event) -> {
            String dbAbilityCode = Convert.toStr(event.key()).replace(Constant.DIGITAL_SYSTEM, "");
            Map<String, Object> newValueMap = objectMapper.convertValue(event.newValue(), new TypeReference<>() {
            });

            if (CollUtil.isNotEmpty(newValueMap)) {
                for (Map.Entry<String, Object> newValueEntry : newValueMap.entrySet()) {
                    String digitalSystemCode = newValueEntry.getKey();
                    Object digitalSystemConnParamObj = newValueEntry.getValue();

                    DigitalSystem<?> digitalSystem = digitalSystemCollection.getDigitalSystem(digitalSystemConnParamObj);
                    digitalSystemCollection.put(dbAbilityCode + "#" + digitalSystemCode, digitalSystem);
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);

        // Subscribe to the cache events on all nodes where the cache is hosted.
        events.remoteListen((uuid, event) -> {
            String dbAbilityCode = Convert.toStr(event.key()).replace(Constant.DIGITAL_SYSTEM, "");
            Map<String, Object> oldValueMap = objectMapper.convertValue(event.oldValue(), new TypeReference<>() {
            });

            if (CollUtil.isNotEmpty(oldValueMap)) {
                for (Map.Entry<String, Object> oldValueEntry : oldValueMap.entrySet()) {
                    String digitalSystemCode = oldValueEntry.getKey();

                    digitalSystemCollection.remove(dbAbilityCode + "#" + digitalSystemCode);
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_REMOVED);
    }
}
