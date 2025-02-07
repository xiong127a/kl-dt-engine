package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.BaseSkeleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteEvents;
import org.apache.ignite.events.CacheEvent;
import org.apache.ignite.events.EventType;
import org.apache.ignite.lang.IgnitePredicate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @date 2024/9/5 18:12
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Component
public class TwinInstanceDistributeService {
    public static final String DIGITAL_TWIN_INSTANCE_PLAN = "digitalTwinInstancePlan";

    @Resource
    private Ignite ignite;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private DigitalTwinService digitalTwinService;

    private Integer currentVersion = 0;

    private static final String localIp = NetUtil.getFirstNonLoopbackAddress(true, false);

    @PostConstruct
    private void monitorDSDefinitionCache() {
        IgniteEvents events = ignite.events();
        DigitalTwinManager twinManager = DigitalTwinManager.getInstance();

        IgnitePredicate<CacheEvent> filter = evt -> DIGITAL_TWIN_INSTANCE_PLAN.equals(evt.key());

        // Subscribe to the cache events on all nodes where the cache is hosted.
        events.remoteListen((uuid, event) -> {

            Map<Integer, Map<String, Set<String>>> newValueMap = objectMapper.convertValue(event.newValue(), new TypeReference<>() {
            });

            if (CollUtil.isNotEmpty(newValueMap)) {

                for (Map.Entry<Integer, Map<String, Set<String>>> versionEntry : newValueMap.entrySet()) {

                    Integer planVersion = versionEntry.getKey();
                    if (currentVersion.equals(planVersion) || planVersion < currentVersion) {
                        log.warn("引擎当前版本与执行计划版本相同，不处理");
                        return true;
                    }

                    for (Map.Entry<String, Set<String>> ipTwinCodesEntry : versionEntry.getValue().entrySet()) {

                        String ip = ipTwinCodesEntry.getKey();
                        Set<String> twinCodes = ipTwinCodesEntry.getValue();
                        if (null != localIp && localIp.equals(ip)) {

                            Set<String> initializedTwinCodes = twinManager.getEntityCollection().values().stream()
                                    .filter(twin -> !(twin instanceof RemoteDigitalTwin))
                                    .map(BaseSkeleton::getCode)
                                    .collect(Collectors.toSet());

                            Set<String> unloadTwinCodes = new HashSet<>(initializedTwinCodes);
                            unloadTwinCodes.removeAll(twinCodes);
                            if (!unloadTwinCodes.isEmpty()) {

                                // 管理器中存在，执行计划中不存在的孪生体code，卸载掉
                                for (String unloadTwinCode : unloadTwinCodes) {
                                    try {
                                        digitalTwinService.destroyDigitalTwin(unloadTwinCode);
                                    } catch (Exception e) {
                                        log.error("Failed to unmount the twin in the manager", e);
                                    }
                                }
                            }

                            twinCodes.removeAll(initializedTwinCodes);
                            for (String twinCode : twinCodes) {
                                // 执行计划中存在，管理器中不存在的孪生体code，加载进来
                                try {
                                    digitalTwinService.createDigitalTwin(twinCode);
                                } catch (Exception e) {
                                    log.error("Failed to create digital twin", e);
                                }
                            }

                            currentVersion = planVersion;
                        }
                    }
                }
            }

            return true;
        }, filter, EventType.EVT_CACHE_OBJECT_PUT);
    }


}
