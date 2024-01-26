package com.zb.kl.skeleton;


import com.zb.kl.handlers.IServiceHandler;
import com.zb.kl.handlers.JavaScriptServiceHandler;
import com.zb.kl.handlers.JavaServiceHandler;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceImplementationDefinition;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.kldtcommons.types.OriginType;
import com.zb.kl.kldtcommons.types.collections.ExtraInfoCollection;
import com.zb.kl.service.IServiceProvider;

import java.util.HashMap;
import java.util.Map;

/**
 *  基础骨架
 *
 * @author wangxy
 * @since 2024-01-09
 */
public abstract class BaseSkeleton {
    private static final String JAVA_TYPE = "java";

    private static final String JS_TYPE = "js";
    private String id;
    private String name;
    private String displayName;
    private String description;

    private OriginType origin = OriginType.Unknown;

    private ExtraInfoCollection extraInfos = new ExtraInfoCollection();

    public String getId() {
        return this.id;
    }

    public void setId(String value) {
        this.id = value;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isBuildIn() {
        return getOrigin() == OriginType.Builtin;
    }

    public boolean isExtension() {
        return getOrigin() == OriginType.Extension;
    }

    public OriginType getOrigin() {
        return this.origin;
    }

    public void setOrigin(OriginType origin) {
        this.origin = origin;
    }

    /**
     * todo 初始化对象，目前是设置对象的属性值
     */
    public abstract void initializeEntity();

    /**
     * todo 初始化对象，目前是设置服务处理器集合
     */
    public abstract void initializeDigitalTwin();

    /**
     * 停止孪生体对象服务,所有进程终结
     */
    public abstract void stopDigitalTwin();

    /**
     * 清理孪生体对象服务,依赖所有资源都置为null,等待垃圾回收器回收
     */
    public abstract void cleanupDigitalTwin();

    /**
     * 获取模型类型
     *
     * @return
     */
    public abstract ModelType getModelType();

    public void setExtraInfos(ExtraInfoCollection value) {
        this.extraInfos = value;
    }

    public ExtraInfoCollection getExtraInfos() {
        return this.extraInfos;
    }

    @Override
    public String toString() {
        return "Id." + getId() + ":ModelType." + getModelType() + ":Name." + getName();
    }

    public Map<String, IServiceHandler> initializeHandlers(IServiceProvider serviceProvider, Class reflectionClass, Map<String, ServiceImplementationDefinition> services) {
        Map<String, IServiceHandler> handlers = new HashMap<>(16);

        if (null == services || services.isEmpty()) {
            return handlers;
        }

        services.values().forEach(impl -> {
            String serviceName = impl.getName();

            // We should ignore subscription's implementations
            ServiceDefinition def = serviceProvider.getServiceDefinition(serviceName);

            if (def == null) {
                return;
            }

            try {
                IServiceHandler handler = createServiceHandler(serviceProvider, impl, reflectionClass);

                if (handler != null) {
                    handlers.put(serviceName, handler);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        return handlers;
    }


    private IServiceHandler createServiceHandler(IServiceProvider serviceProvider, ServiceImplementationDefinition serviceImplementation, Class reflectionClass) throws Exception {
        IServiceHandler handler = null;

        if (JAVA_TYPE.equals(serviceImplementation.getProcessType())) {
            handler = new JavaServiceHandler(reflectionClass);
        } else if (JS_TYPE.equals(serviceImplementation.getProcessType())) {
            handler = JavaScriptServiceHandler.class.newInstance();
        }

        if (handler != null) {
            handler.setServiceImplementation(serviceImplementation);
            handler.setServiceDefinition(serviceProvider.getServiceDefinition(serviceImplementation.getName()));

            handler.initialize();
        }

        return handler;
    }


}
