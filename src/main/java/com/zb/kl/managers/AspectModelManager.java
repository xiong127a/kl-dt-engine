package com.zb.kl.managers;


import cn.hutool.core.util.StrUtil;
import com.zb.kl.kldtcommons.metadata.AspectDefinition;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.skeleton.AspectModel;

/**
 * 数字模型管理器
 *
 * @author wangxy
 * @since 2024-01-09
 */
public final class AspectModelManager extends BaseManager<AspectModel, AspectDefinition> {
    private AspectModelManager() {
        entityType = ModelType.AspectModel;
    }

    private static final class SingletonHolder {
        static final AspectModelManager SINGLETON = new AspectModelManager();
    }

    public static AspectModelManager getInstance() {
        return SingletonHolder.SINGLETON;
    }

    @Override
    public AspectModel fromDocument(AspectDefinition document) throws Exception {
        if (null == document) {
            throw new Exception("Invalid document for create AspectModel. document can't be null.");
        }

        return AspectModel.fromDocument(document);
    }

    @Override
    public void createEntityReally(AspectModel entity) throws Exception {
        if (null == entity || StrUtil.isBlank(entity.getId())) {
            return;
        }

        if (null != getEntityCollection().get(entity.getId())) {
            throw new Exception("unable to create aspectModel because " + entity.getName() + " already exist !");
        }

        getEntityCollection().put(entity.getId(), entity);
    }

    @Override
    public AspectModel getEntityReally(String flag) {
        if (StrUtil.isBlank(flag)) {

            return null;
        }

        return getEntityCollection().get(flag);

    }


}
