package com.zb.kl.managers;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.zb.kl.kldtcommons.common.RESTAPIConstants;
import com.zb.kl.kldtcommons.common.exceptions.InvalidRequestException;
import com.zb.kl.kldtcommons.metadata.BaseDefinition;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.skeleton.BaseSkeleton;
import org.apache.commons.lang3.StringUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 *  基础管理器
 *
 * @author wangxy
 * @since 2024-01-09
 */
public abstract class BaseManager<T extends BaseSkeleton, D extends BaseDefinition> {
    public static final Logger LOGGER = LoggerFactory.getLogger(BaseManager.class);

    protected ModelType entityType = ModelType.Unknown;

    /**********************************API FOR LIFECYCLE*****************************START/
     /**
     * todo 初始化对象，目前是设置对象的属性值
     *
     * @param entity
     */
    public void initializeEntity(T entity) {
        try {
            entity.initializeEntity();
        } catch (Throwable e) {
            LOGGER.error("Unable To Initialize Entity {} in {}", entity.getName(), getModelType().name(), e);
        }
    }

    /**
     * todo 初始化对象，目前是设置服务处理器集合
     *
     * @param entity
     */
    public void initializeDigitalTwin(T entity) {
        try {
            entity.initializeDigitalTwin();
        } catch (Throwable e) {
            LOGGER.error("Unable To Initialize DigitalTwin {} in {}", entity.getName(), getModelType().name(), e);
        }
    }

    /**
     * todo 停止孪生体对象服务,所有进程终结,解决订阅关系,目前未实现
     *
     * @param entity
     */
    public void stopDigitalTwin(T entity) {
        try {
            entity.stopDigitalTwin();
        } catch (Throwable e) {
            LOGGER.error("Unable To Stop DigitalTwin {} in {}", entity.getName(), getModelType().name(), e);
        }
    }

    /**
     * 清理孪生体对象服务,依赖所有资源都置为null,等待垃圾回收器回收
     *
     * @param entity
     */
    public void cleanupDigitalTwin(T entity) {
        try {
            entity.cleanupDigitalTwin();
        } catch (Throwable e) {
            LOGGER.error("Unable To Cleanup DigitalTwin {} in {}", entity.getName(), getModelType().name(), e);
        }
    }

    /**********************************API FOR LIFECYCLE*****************************END/

     /**
     * 使用定义信息构建对象
     *
     * @param document
     * @return
     * @throws Exception
     */
    public abstract T fromDocument(D document) throws Exception;

    /**
     * 创建对象交给管理器管理
     *
     * @param entity
     * @throws Exception
     */
    public abstract void createEntityReally(T entity) throws Exception;

    /**
     * 创建对象交给管理器管理
     *
     * @param baseSkeleton
     * @return
     */
    public abstract T getEntityReally(T baseSkeleton);

    /**
     * 删除对象
     *
     * @param baseSkeleton
     * @return
     */
    public abstract void deleteEntityReally(T baseSkeleton);

    /**
     * 更新对象
     *
     * @param baseSkeleton
     * @return
     */
    public abstract void updateEntityReally(T baseSkeleton);

    public ModelType getModelType() {
        return this.entityType;
    }

   /* public int getTotalCount() {

        return getEntityCollection().size();
    }

    public boolean hasEntity(String entityName) {
        if (StringUtils.isBlank(entityName)) {
            return false;
        }

        return getEntityCollection().containsKey(entityName);
    }*/

    public T getEntity(T baseSkeleton) {
        return getEntityReally(baseSkeleton);
    }

    public void createEntity(T entity) throws Exception {
        createEntityReally(entity);
    }

    public T checkExists(T baseSkeleton) throws Exception {
        T existingEntity = getEntity(baseSkeleton);

        if (existingEntity == null) {
            throw new InvalidRequestException(getModelType().name() + " " + baseSkeleton.getName() + " Does Not Exist",
                    RESTAPIConstants.StatusCode.STATUS_NOT_FOUND);
        }

        return existingEntity;
    }

    public void deleteEntity(T baseSkeleton) throws Exception {
        T entity = checkExists(baseSkeleton);

        if (entity.isBuildIn()) {
            throw new Exception("Cannot delete system entity [" + baseSkeleton.getName() + "]");
        }

        deleteEntityReally(baseSkeleton);
    }

    public void updateEntity(T entity) throws Exception {
        T oldEntity = checkExists(entity);

        if (oldEntity.isBuildIn()) {
            throw new Exception("Cannot update system entity [" + entity.getName() + "]");
        }

        updateEntityReally(entity);
    }

}
