package com.zb.kl.handlers;

import java.util.concurrent.ConcurrentHashMap;
import java.lang.reflect.InvocationTargetException;
import java.lang.annotation.Annotation;
import java.util.HashMap;
import java.util.Map;
import java.lang.reflect.Method;

import com.zb.kl.kldtcommons.handlers.JavaProcessor;
import com.zb.kl.kldtcommons.metadata.DataSchemaDefinition;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtcommons.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * java具体执行器
 */
public final class JavaProcessorImpl implements JavaProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(JavaProcessor.class);

    private static final Map<Class<?>, Method[]> METHODS_MAP = new HashMap<>();
    private static final Map<Class<?>, Map<String, JavaProcessor>> REFLECTION_PROCESSOR_MAP = new ConcurrentHashMap<>();
    private Class<?> clazz;
    private Class<?>[] parameterTypes;
    private String[] parameterNames;
    private DataType[] dataTypes;
    private Object[] defaultValues;
    private DataType resultType;
    private String resultName;
    private Method method;

    public JavaProcessorImpl() {
    }

    private JavaProcessorImpl(Class<?> clazz, ServiceDefinition serviceDefinition) throws Exception {
        parameterTypes = null;
        parameterNames = new String[0];
        dataTypes = new DataType[0];
        defaultValues = new Object[0];
        resultType = DataType.NOTHING;
        resultName = "?????";
        method = null;

        this.clazz = clazz;

        init(clazz, serviceDefinition);
    }

    @Override
    public JavaProcessor getInstance(Class<?> clazz, ServiceDefinition serviceDefinition) throws Exception {
        initAndCache(clazz, serviceDefinition, null);

        return REFLECTION_PROCESSOR_MAP.get(clazz).get(serviceDefinition.getName());
    }

    private static void initAndCache(Class<?> clazz, ServiceDefinition serviceDefinition, JavaProcessor processor) throws Exception {
        String serviceName = serviceDefinition.getName();
        if (!REFLECTION_PROCESSOR_MAP.containsKey(clazz) || !REFLECTION_PROCESSOR_MAP.get(clazz).containsKey(serviceName)) {

            Map<String, JavaProcessor> classMap = REFLECTION_PROCESSOR_MAP.computeIfAbsent(clazz, k -> new HashMap<>(16));

            if (!classMap.containsKey(serviceName)) {

                synchronized (classMap) {

                    if (classMap.containsKey(serviceName)) {
                        return;
                    }

                    if (processor == null) {
                        processor = new JavaProcessorImpl(clazz, serviceDefinition);
                    }

                    classMap.put(serviceName, processor);
                }
            }
        }
    }

    private void init(Class<?> clazz, ServiceDefinition serviceDefinition) throws Exception {
        String serviceName = serviceDefinition.getName();
        boolean isFunded = false;
        for (Method m : getMethods(clazz)) {

            KLServiceDefinition serviceDefAnnt = m.getAnnotation(KLServiceDefinition.class);

            if (null == serviceDefAnnt) {
                continue;
            }

            if (m.getName().equalsIgnoreCase(serviceName)) {
                isFunded = compareJavaMethodToServiceDefinition(serviceDefinition, m);

                if (isFunded) {
                    break;
                }
            }
        }
        if (null == method || !isFunded) {

            throw new Exception("Unable to bind service [" + serviceName + "] to method on class [" + clazz.getName() + "]");
        }
    }

    private boolean compareJavaMethodToServiceDefinition(ServiceDefinition serviceDefinition, Method method) {
        this.method = method;

        method.setAccessible(true);

        FieldDefinition result = serviceDefinition.getResult();

        if (null != result) {
            resultType = DataType.fromFriendlyName(result.getDataType());
            resultName = result.getName();
        }

        parameterTypes = method.getParameterTypes();
        int methodParamLen = parameterTypes.length;
        int serviceParametersCount = serviceDefinition.getParameters().size();

        if (methodParamLen <= 0) {
            return 0 == serviceParametersCount;
        }

        parameterNames = new String[methodParamLen];
        dataTypes = new DataType[methodParamLen];
        defaultValues = new Object[methodParamLen];

        Annotation[][] parameterAnnotations = method.getParameterAnnotations();
        int argIndex = 0;

        for (Annotation[] annotations : parameterAnnotations) {

            for (Annotation annotation : annotations) {

                if (!(annotation instanceof KLServiceParameter)) {
                    continue;
                }

                KLServiceParameter paramAnnotation = (KLServiceParameter) annotation;
                String paramName = paramAnnotation.name();
                parameterNames[argIndex] = paramName;
                dataTypes[argIndex] = DataType.valueOf(paramAnnotation.dataType());

                FieldDefinition fd = serviceDefinition.getParamDefinition(paramName);

                if (fd == null) {
                    break;
                }

                if (fd.getDefaultValue() != null) {
                    defaultValues[argIndex] = fd.getDefaultValue().clone();
                }

                break;
            }

            argIndex++;
        }

        return argIndex == serviceParametersCount;
    }

    private Method[] getMethods(Class<?> clazz) {
        if (!METHODS_MAP.containsKey(clazz)) {

            synchronized (METHODS_MAP) {

                if (!METHODS_MAP.containsKey(clazz)) {
                    METHODS_MAP.put(clazz, clazz.getMethods());
                }
            }
        }

        return METHODS_MAP.get(clazz);
    }

    @Override
    public DataSet processService(Object serviceProvider, KVCollection params) throws Exception {
        if (LOG.isDebugEnabled()) {
            LOG.debug("Execute method[{}] on Object[{}]--is instanceof [{}].", method, serviceProvider, clazz);
        }

        /*praper the arguments*/
        Object[] argList = new Object[parameterTypes.length];

        if (null != params) {

            int idx = 0;
            for (String param : parameterNames) {

                Object oValue = params.getValue(param);

                if (oValue != null) {
                    argList[idx] = parameterTypes[idx].cast(DataType.convertToPrimitive(oValue, dataTypes[idx]).getValue());

                    idx++;

                    continue;
                }

                oValue = defaultValues[idx];
                if (null == oValue) {
                    idx++;

                    continue;
                }

                try {
                    argList[idx] = parameterTypes[idx].cast(oValue);

                    idx++;
                } catch (ClassCastException exp) {
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("WARNING: Got casting exception from [{}] to [{}] - [{}]. Making another attempt...",
                                oValue, parameterTypes[idx], exp.getMessage());
                    }

                    if (oValue instanceof IBasicType) {
                        argList[idx] = parameterTypes[idx].cast(((IBasicType) oValue).getValue());

                        idx++;

                        continue;
                    }

                    throw exp;
                }
            }
        }

        Object retObj = null;
        try {
            LOG.info("ServiceProvider:[{}], methodName:[{}],parameterNames:[{}], params[{}], argList:[{}]", serviceProvider, method.getName(), parameterNames, params, argList);

            retObj = method.invoke(serviceProvider, argList);
        } catch (InvocationTargetException eInvoke) {
            LOG.error("java service handler execution failed.", eInvoke);

            Throwable cause = eInvoke.getCause();
            if (cause instanceof NoClassDefFoundError || cause instanceof IllegalAccessError
                    || cause instanceof VerifyError || cause instanceof NoSuchMethodError
                    || cause instanceof NullPointerException) {
                LOG.error("java service handler execution failed.", eInvoke);
            }

            if (cause instanceof Exception) {
                throw (Exception) cause;
            }

            throw new Exception(cause.getMessage());
        } catch (Exception e) {
            LOG.error("Method execute error !", e);
        }

        if (retObj == null) {
            return new DataSet();
        }

        if (retObj instanceof DataSet) {
            return (DataSet) retObj;
        }

        if (resultType != DataType.NOTHING) {
            IBasicType returnObject = DataType.convertToPrimitive(retObj, resultType);

            return createDataSetFromPrimitive(resultName, returnObject);
        }

        return new DataSet();
    }

    private static DataSet createDataSetFromPrimitive(String fieldName, IBasicType value) {
        if (value.getDataType() == DataType.DATASET) {
            return (DataSet) value.getValue();
        }

        DataSchemaDefinition t = new DataSchemaDefinition();
        t.addFieldDefinition(new FieldDefinition(fieldName, value.getDataType().name()));

        DataSet table = new DataSet();
        table.setDataSchema(t);
        KVCollection values = new KVCollection();
        values.put(fieldName, value);
        table.addRow(values);

        return table;
    }

}
