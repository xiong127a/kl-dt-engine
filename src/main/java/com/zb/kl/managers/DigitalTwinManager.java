package com.zb.kl.managers;

import cn.hutool.core.util.StrUtil;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.skeleton.DigitalTwin;

/**
 *
 * @author wangxy
 * @since 2024-01-09
 */
public final class DigitalTwinManager extends BaseManager<DigitalTwin, TwinningDefinition> {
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
        if (null == entity || StrUtil.isBlank(entity.getFlowId()) || StrUtil.isBlank(entity.getId())) {
            LOGGER.warn("Lack Necessity Info Entity Or FlowId Or Id");

            return;
        }

        if (null != getEntityCollection().get(entity.getFlowId() + entity.getId())) {
            throw new Exception("unable to create Digital Twin because " + entity.getName() + " Already exist !");
        }

        getEntityCollection().put(entity.getFlowId() + entity.getId(), entity);
    }

    @Override
    public DigitalTwin getEntityReally(String flag) {
        if (StrUtil.isBlank(flag)) {

            return null;
        }

        DigitalTwin entity = getEntityCollection().get(flag);

        return entity;
    }

}
