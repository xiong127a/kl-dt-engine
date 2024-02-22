//package com.zb.kl.parser;
//
//import com.zb.kl.kldtcommons.metadata.*;
//import com.zb.kl.kldtcommons.metadata.annotations.*;
//import com.zb.kl.skeleton.BaseSkeleton;
//import lombok.extern.slf4j.Slf4j;
//
//import java.lang.annotation.Annotation;
//import java.lang.reflect.Method;
//import java.util.Map;
//import java.util.Objects;
//
//@Slf4j
//public abstract class AnnotationParser<T extends BaseSkeleton, D extends BaseModelDefinition> {
//    private ClassLoader classLoader = null;
//
//    public abstract Map<String, D> getCacheMap();
//
//    public Class<? extends T> forClazz(String className) {
//        try {
//            if (this.classLoader == null) {
//                classLoader = this.getClass().getClassLoader();
//            }
//
//            return (Class<? extends T>) Class.forName(className, true, this.classLoader);
//
//        } catch (Exception e) {
//            log.error("生成class失败" + className);
//            throw new RuntimeException("生成class失败");
//        }
//    }
//
//    public D createInternalShape(Class<T> entityClass) {
//        try {
//
//            if (entityClass == null) {
//                return null;
//            }
//            Map<String, D> BaseModelDefinitionMap = getCacheMap();
//            String entityClassName = entityClass.getName();
//            D BaseModelDefinition = BaseModelDefinitionMap.get(entityClassName);
//            if (BaseModelDefinition == null) {
//                synchronized (BaseModelDefinitionMap) {
//                    BaseModelDefinition = BaseModelDefinitionMap.get(entityClassName);
//                    if (BaseModelDefinition == null) {
//                        BaseModelDefinition = createInternalShape(entityClass, false);
//                        BaseModelDefinition.setSkeleton(entityClass.getName());
//                        BaseModelDefinitionMap.put(BaseModelDefinition.getName(), BaseModelDefinition);
//                    }
//                }
//            }
//            return BaseModelDefinition;
//        } catch (Exception e) {
//            log.error("生成document文件失败" + entityClass.getName(), e);
//            throw new RuntimeException("生成document文件失败");
//        }
//    }
//
//
//    public void removeInternalShape(String entityClassName) {
//        if (entityClassName == null) {
//            return;
//        }
//        Map<String, D> baseModelCache = getCacheMap();
//        D BaseModelDefinition = baseModelCache.get(entityClassName);
//        if (BaseModelDefinition == null) {
//            return;
//        }
//
//        synchronized (baseModelCache) {
//            BaseModelDefinition = baseModelCache.get(entityClassName);
//            if (BaseModelDefinition != null) {
//                baseModelCache.remove(entityClassName);
//            }
//        }
//    }
//
//    public D createInternalShape(Class<? extends T> clazz, boolean includeSuperClasses) {
//        D BaseModelDefinition = getDocument();
//
//
//        while (clazz != null) {
//
//            //添加名称
//            BaseModelDefinition.setName(getName(clazz));
//
//            //添加父节点
//            fillParentId(BaseModelDefinition, clazz);
//
//            //添加属性
//            fillPropertyDefinition(BaseModelDefinition, clazz);
//
//            //添加属性绑定信息
//            fillPropertyBinding(BaseModelDefinition, clazz);
//
//            //添加服务
//            fillServiceDefinition(BaseModelDefinition, clazz);
//
//            if (includeSuperClasses) {
//                //clazz = clazz.getSuperclass();
//                //continue;
//            }
//            clazz = null;
//        }
//
//        return BaseModelDefinition;
//    }
//
//    public void fillParentId(D BaseModelDefinition, Class<? extends T> clazz) {
//    }
//
//    public abstract D getDocument();
//
//
//    public abstract String getName(Class<? extends T> clazz);
//
//    /**
//     * 填充属性信息
//     * @param BaseModelDefinition document
//     * @param clazz 类class
//     */
//    public void fillPropertyDefinition(D BaseModelDefinition, Class<? extends T> clazz) {
//        KLPropertyDefinitions propertyDefinitions = clazz.getAnnotation(KLPropertyDefinitions.class);
//        if (Objects.isNull(propertyDefinitions)) {
//            return;
//        }
//        for (KLPropertyDefinition internalPropertyDefinition : propertyDefinitions.properties()) {
//
//            PropertyDefinition PropertyDefinition = new PropertyDefinition();
//            PropertyDefinition.setName(internalPropertyDefinition.name());
//            PropertyDefinition.setDescription(internalPropertyDefinition.description());
//            PropertyDefinition.setDataType(internalPropertyDefinition.dataType());
//
//            BaseModelDefinition.getProperties().add(PropertyDefinition);
//        }
//
//    }
//
//    /**
//     * 填充属性绑定信息
//     * @param BaseModelDefinition document
//     * @param clazz 类class
//     */
//    public void fillPropertyBinding(D BaseModelDefinition, Class<? extends T> clazz) {
//
//    }
//
//    /**
//     * 获取服务相关信息
//     * @param BaseModelDefinition document
//     * @param clazz 类class
//     */
//    public void fillServiceDefinition(D BaseModelDefinition, Class<? extends T> clazz) {
//        for (Method m : clazz.getMethods()) {
//            if (m.getDeclaringClass().getName().equals(clazz.getName())) {
//                fillServiceDefinition(BaseModelDefinition, m);
//            }
//        }
//    }
//
//    /**
//     * 获取服务相关信息
//     * @param BaseModelDefinition document
//     * @param m 方法
//     */
//    public void fillServiceDefinition(D BaseModelDefinition, Method m) {
//
//        KLServiceDefinition internalServiceDefinition = m.getAnnotation(KLServiceDefinition.class);
//        if (internalServiceDefinition != null) {
//
//            ServiceDefinition ServiceDefinition = new ServiceDefinition();
//
//            ServiceDefinition.setName(internalServiceDefinition.name());
//            ServiceDefinition.setDescription(internalServiceDefinition.description());
//
//            Annotation[][] parameterAnnotations = m.getParameterAnnotations();
//
//
//            for (Annotation[] annotations : parameterAnnotations) {
//                for (Annotation annotation : annotations) {
//                    if (annotation instanceof KLServiceParameter) {
//                        KLServiceParameter paramAnnotation = (KLServiceParameter) annotation;
//
//                        FieldDefinition field = new FieldDefinition(paramAnnotation.name(), paramAnnotation.description(), paramAnnotation.dataType());
//
//                        ServiceDefinition.getParameters().add(field);
//
//                    }
//                }
//            }
//
//            KLServiceResult internalResultDefinition = m.getAnnotation(KLServiceResult.class);
//            if (internalResultDefinition != null) {
//
//                FieldDefinition result = new FieldDefinition(internalResultDefinition.name(), internalResultDefinition.description(), internalResultDefinition.dataType());
//
//                ServiceDefinition.setResults(result);
//            }
//
//            BaseModelDefinition.getServices().add(ServiceDefinition);
//
//            ServiceImplementationDefinition serviceImplementation = new ServiceImplementationDefinition();
//            serviceImplementation.setName(ServiceDefinition.getName());
//            serviceImplementation.setDescription(ServiceDefinition.getDescription());
//            serviceImplementation.setProcessType("java");
//
//            BaseModelDefinition.getServiceImplementations().add(serviceImplementation);
//
//        }
//    }
//
//}
