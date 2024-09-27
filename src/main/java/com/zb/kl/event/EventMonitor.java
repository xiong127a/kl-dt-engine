package com.zb.kl.event;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.DigitalSystemCollection;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgnitePredicate;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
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
     * 	    key:digital:system:[abilityCode]
     * 	    hashKey:[instanceId]
     * 	    hashValue[实例参数]
     *
     */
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

                    String digitalSystemKey = dbAbilityCode + "#" + digitalSystemCode;
                    if (digitalSystemCollection.containsKey(digitalSystemKey)) {
                        Map<String, Object> originDigitalSystemConnParam = digitalSystemCollection.get(digitalSystemKey).getDefinition().getDigitalSystemConnParam();

                        if (!digitalSystemConnParamObj.toString().equals(originDigitalSystemConnParam.toString())){
                            DigitalSystem<?> digitalSystem = digitalSystemCollection.initDigitalSystem(digitalSystemConnParamObj);
                            digitalSystemCollection.put(digitalSystemKey, digitalSystem);
                        }
                    }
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

                    String digitalSystemKey = dbAbilityCode + "#" + digitalSystemCode;
                    if (digitalSystemCollection.containsKey(digitalSystemKey)){
                        digitalSystemCollection.remove(digitalSystemKey);
                    }
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_REMOVED);
    }

    public static void main(String[] args) {
        HashMap<@Nullable Object, @Nullable Object> map = Maps.newHashMap();
        map.put(1, 1);

        HashMap<@Nullable Object, @Nullable Object> map2 = Maps.newHashMap();
        map2.put(1, 2);

        System.out.println(JSON.toJSONString(map).equals(JSON.toJSONString(map2)));
    }
}
