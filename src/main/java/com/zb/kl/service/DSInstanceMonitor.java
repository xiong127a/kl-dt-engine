package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.DigitalSystemCollection;
import jodd.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgniteBiPredicate;
import org.apache.ignite.lang.IgnitePredicate;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import java.io.Serial;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ignite 瘦客户端启动时，需要package engine项目，需要存在一个 DSInstanceMonitor_bak2.class 类文件，否则会启动失败。
 *
 * <p>
 * @date 2025/3/11 15:13
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Component
public class DSInstanceMonitor {
    @Resource
    private Ignite ignite;
    @Resource
    private ObjectMapper objectMapper;
    @Resource
    private DigitalSystemCollection digitalSystemCollection;
    @Resource
    private YmlPropConfig ymlPropConfig;

    /**
     * 监控数字系统定义缓存变化
     * <p>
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
     *      String 结构
     * 	    key:DIGITAL:SYSTEM:[abilityCode]:[digitalSystemId]
     * 	    value[实例参数] [序列化结果]
     *
     */
    @PostConstruct
    private void monitorDSDefinitionCache() {
        if ("edge".equals(ymlPropConfig.getIgniteExecuteModel())){
            log.warn("边缘端模式启动，不需要监控数字系统变化");
            return;
        }
        IgniteEvents events = ignite.events();

        // 在远程节点上调用的过滤器回调。只有通过远程筛选器的事件才会被发送到本地节点
        IgnitePredicate<CacheEvent> filter = evt -> {
//            log.info("远程事件: [名称={}] [key={}] [触发节点={}].", evt.name(), evt.key(), evt.eventNode().addresses());
            return Convert.toStr(evt.key()).startsWith(Constant.DIGITAL_SYSTEM);
        };

        IgniteBiPredicate<UUID, CacheEvent> initOrUpdateCallBack = getInitOrUpdateCallBack();

        /*
         * 数字系统实例初始化或更新 监听
         *
         * 向群集组中的所有节点（可能包括本地节点，如果它也属于群集组）添加指定事件的事件监听器。
         * 这意味着在此集群组中通过远程过滤器的任何节点上发生的所有事件将发送到本地节点以获取本地侦听器通知。
         */
        events.remoteListen(initOrUpdateCallBack, filter, EventType.EVT_CACHE_OBJECT_PUT);

        IgniteBiPredicate<UUID, CacheEvent> destroyCallBack = getDestroyCallBack();

        // 数字系统实例销毁 监听
        events.remoteListen(destroyCallBack, filter, EventType.EVT_CACHE_OBJECT_REMOVED);
    }

    @NotNull
    private IgniteBiPredicate<UUID, CacheEvent> getInitOrUpdateCallBack() {
        return new IgniteBiPredicate<>() {
            @Serial
            private static final long serialVersionUID = 8518066281225678637L;

            @Override
            public boolean apply(UUID uuid, CacheEvent event) {
                try {
                    log.info("数字系统实例初始化或更新 [节点={}]", event.eventNode().id());

                    String dbAbilityCode = extractAbilityCode(event.key());
                    Map<String, Object> newValueMap = safelyConvertValue(event.newValue());

                    if (CollUtil.isEmpty(newValueMap)) return true;

                    String instanceId = extractInstanceId(newValueMap);
                    if (StringUtil.isBlank(instanceId)) return true;

                    synchronized (digitalSystemCollection) {
                        handleSystemUpdate(dbAbilityCode, newValueMap, instanceId);
                    }
                } catch (Exception e) {
                    log.error("处理缓存更新事件异常", e);
                }
                return true;
            }
        };
    }

    @NotNull
    private IgniteBiPredicate<UUID, CacheEvent> getDestroyCallBack() {
        return new IgniteBiPredicate<>() {
            @Serial
            private static final long serialVersionUID = 8518066281225678637L;

            @Override
            public boolean apply(UUID uuid, CacheEvent event) {
                try {
                    log.info("数字系统实例销毁 [节点={}]", event.eventNode().id());

                    Map<String, Object> oldValueMap = safelyConvertValue(event.oldValue());
                    if (CollUtil.isEmpty(oldValueMap)) return true;

                    String instanceId = extractInstanceId(oldValueMap);
                    if (StringUtil.isBlank(instanceId)) return true;

                    synchronized (digitalSystemCollection) {
                        handleSystemRemoval(instanceId);
                    }
                } catch (Exception e) {
                    log.error("处理缓存移除事件异常", e);
                }
                return true;
            }
        };
    }

    // 提取公共方法
    private String extractAbilityCode(Object key) {
        return String.valueOf(key).split(":")[2];
    }

    private String extractInstanceId(Map<String, Object> valueMap) {
        Object idObj = valueMap.get("id");
        return (idObj != null) ? String.valueOf(idObj) : null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> safelyConvertValue(Object value) {
        try {
            return objectMapper.convertValue(value, new TypeReference<>() {
            });
        } catch (IllegalArgumentException e) {
            log.warn("对象转换异常", e);
            return new HashMap<>();
        }
    }

    private void handleSystemUpdate(String abilityCode, Map<String, Object> newValue, String instanceId) {
        if (!digitalSystemCollection.containsKey(instanceId)) {
            log.info("数字系统实例[id={}]未使用，所以忽略", instanceId);
            return;
        }

        DigitalSystem<?, ?> existing = digitalSystemCollection.get(instanceId);
        Map<String, Object> originParams = existing.getDefinition().getDigitalSystemConnParam();

        if (isConnectionParamChanged(originParams, newValue)) {
            DigitalSystem<?, ?> updated = digitalSystemCollection.initDigitalSystem(abilityCode, newValue);
            digitalSystemCollection.put(instanceId, updated);
            log.info("数字系统实例[id={}]连接参数已更新", instanceId);
        }
    }

    private void handleSystemRemoval(String instanceId) {
        DigitalSystem<?, ?> removed = digitalSystemCollection.remove(instanceId);
        if (removed != null) {
            log.info("数字系统实例[id={}]已销毁", instanceId);
        }
    }

    private boolean isConnectionParamChanged(Map<String, Object> origin, Map<String, Object> current) {
        if (origin == null) return current != null;
        if (current == null) return true;

        // 标准化比较逻辑
        String originStr = serializeWithTypeConversion(origin);
        String currentStr = serializeWithTypeConversion(current);
        return !originStr.equals(currentStr);
    }

    private String serializeWithTypeConversion(Map<String, Object> params) {
        try {
            // 处理特殊类型转换
            Map<String, Object> cloned = new HashMap<>(params);
            if ("LLM".equals(cloned.get("dbType"))) {
                cloned.put("dbType", "VLLM");
            }
            return objectMapper.writeValueAsString(cloned);
        } catch (JsonProcessingException e) {
            log.error("序列化异常", e);
            return "";
        }
    }
}
