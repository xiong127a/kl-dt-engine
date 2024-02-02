package com.zb.kl.managers;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.skeleton.DigitalTwin;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author wangxy
 * @since 2024-01-09
 */
public final class DigitalTwinManager extends BaseManager<DigitalTwin, TwinningDefinition> {
    private final Map<String, Map<String, DigitalTwin>> entityCollections = new ConcurrentHashMap<>();

    private DigitalTwinManager() {
        entityType = ModelType.DigitalTwin;
    }

    private static final class SingletonHolder {
        static final DigitalTwinManager SINGLETON = new DigitalTwinManager();
    }

    public static DigitalTwinManager getInstance() {
        return SingletonHolder.SINGLETON;
    }

    @Override
    public DigitalTwin fromDocument(TwinningDefinition document) throws Exception {
        if (null == document) {
            throw new Exception("Invalid document for create DigitalTwin. document can't be null.");
        }

        return DigitalTwin.fromDocument(document);
    }

    @Override
    public void createEntityReally(DigitalTwin entity) throws Exception {
        if (null == entity || StrUtil.isBlank(entity.getName()) || StrUtil.isBlank(entity.getFlowId()) || StrUtil.isBlank(entity.getId())) {
            LOGGER.warn("Lack Necessity Info eg Entity, Name, FlowId, Id");

            return;
        }

        Map<String, DigitalTwin> digitalTwinMap = getEntityCollection().get(entity.getName());

        if (null != digitalTwinMap) {

            if (null != digitalTwinMap.get(entity.getFlowId() + entity.getId())) {
                throw new Exception("unable to create Digital Twin because entityName " + entity.getName() + ", flowId "
                        + entity.getFlowId() + " id " + entity.getId() + " Already exist !");
            }
        }

        digitalTwinMap = getEntityCollection().computeIfAbsent(entity.getName(), k -> Maps.newHashMap());

        digitalTwinMap.put(entity.getFlowId() + entity.getId(), entity);
    }

    @Override
    public DigitalTwin getEntityReally(DigitalTwin digitalTwin) {
        if (StrUtil.isBlank(digitalTwin.getName())) {

            LOGGER.error("Lack Necessity Info EntityName !");

            return null;
        }

        Map<String, DigitalTwin> digitalTwinMap = getEntityCollection().get(digitalTwin.getName());
        if (null != digitalTwinMap) {

            if (StrUtil.isNotBlank(digitalTwin.getFlowId()) && StrUtil.isNotBlank(digitalTwin.getId())) {
                LOGGER.warn("Use DigitalTwin FlowId And DigitalTwin Id Get DigitalTwin !");

                DigitalTwin result = digitalTwinMap.get(digitalTwin.getFlowId() + digitalTwin.getId());

                if (null == result) {
                    LOGGER.warn(digitalTwin.getName() + " DigitalTwin Not Found !");
                }

                return result;
            }

            Optional<DigitalTwin> digitalTwinOptional = digitalTwinMap.values().stream().findAny();

            return digitalTwinOptional.orElse(null);

        } else {
            LOGGER.warn(digitalTwin.getName() + " DigitalTwin Not Found !");

            return null;
        }
    }

    @Override
    public void deleteEntityReally(DigitalTwin digitalTwin) {
        if (StrUtil.isBlank(digitalTwin.getName()) || StrUtil.isBlank(digitalTwin.getFlowId()) || StrUtil.isBlank(digitalTwin.getId())) {

            LOGGER.warn("Lack Necessity Info eg Entity, Name, FlowId, Id");

            return;
        }

        Map<String, DigitalTwin> digitalTwinMap = getEntityCollection().get(digitalTwin.getName());

        if (null != digitalTwinMap) {
            digitalTwinMap.remove(digitalTwin.getFlowId() + digitalTwin.getId());

            if (CollUtil.isEmpty(digitalTwinMap)) {
                getEntityCollection().remove(digitalTwin.getName());
            }
        }
    }

    @Override
    public void updateEntityReally(DigitalTwin digitalTwin) {
        if (StrUtil.isBlank(digitalTwin.getName()) || StrUtil.isBlank(digitalTwin.getFlowId()) || StrUtil.isBlank(digitalTwin.getId())) {

            LOGGER.warn("Lack Necessity Info eg Entity, Name, FlowId, Id");

            return;
        }

        Map<String, DigitalTwin> digitalTwinMap = getEntityCollection().get(digitalTwin.getName());

        if (null != digitalTwinMap) {
            digitalTwinMap.put(digitalTwin.getFlowId() + digitalTwin.getId(), digitalTwin);
        }
    }

    public Map<String, Map<String, DigitalTwin>> getEntityCollection() {
        return entityCollections;
    }
}
