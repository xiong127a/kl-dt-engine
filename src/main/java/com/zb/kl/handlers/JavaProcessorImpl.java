package com.zb.kl.handlers;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.zb.kl.kldtcommons.entity.dto.aitools.ToolResult;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLAiToolDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
    @JsonIgnore
    private Object[] defaultValues;
    private DataType resultType;
    private String resultName;
    @JsonIgnore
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

    private static void initAndCache(Class<?> clazz, ServiceDefinition serviceDefinition, JavaProcessor processor) throws Exception {
        String serviceCode = serviceDefinition.getCode();
        if (!REFLECTION_PROCESSOR_MAP.containsKey(clazz) || !REFLECTION_PROCESSOR_MAP.get(clazz).containsKey(serviceCode)) {

            Map<String, JavaProcessor> classMap = REFLECTION_PROCESSOR_MAP.computeIfAbsent(clazz, k -> new HashMap<>(16));

            if (!classMap.containsKey(serviceCode)) {

                synchronized (classMap) {

                    if (classMap.containsKey(serviceCode)) {
                        return;
                    }

                    if (processor == null) {
                        processor = new JavaProcessorImpl(clazz, serviceDefinition);
                    }

                    classMap.put(serviceCode, processor);
                }
            }
        }
    }

    private static DataSet createDataSetFromPrimitive(String fieldName, IBasicType value) {
        if (value.getDataType() == DataType.DATASET) {
            return (DataSet) value.getValue();
        }

        DataSchemaDefinition t = new DataSchemaDefinition();
        //TODO execute method and convert primitive value need name. Need carding optimization
//        t.addFieldDefinition(new FieldDefinition(fieldName, value.getDataType().name()));
        t.addFieldDefinition(new FieldDefinition(fieldName, fieldName, fieldName, value.getDataType().name()));

        DataSet table = new DataSet();
        table.setSchema(t);
        KVCollection values = new KVCollection();
        values.put(fieldName, value);
        table.addRow(values);

        return table;
    }

    @Override
    public JavaProcessor getInstance(Class<?> clazz, ServiceDefinition serviceDefinition) throws Exception {
        initAndCache(clazz, serviceDefinition, null);

        return REFLECTION_PROCESSOR_MAP.get(clazz).get(serviceDefinition.getCode());
    }

    private void init(Class<?> clazz, ServiceDefinition serviceDefinition) throws Exception {
        String serviceCode = serviceDefinition.getCode();
        boolean isFunded = false;
        for (Method m : getMethods(clazz)) {

            KLServiceDefinition serviceDefAnnt = m.getAnnotation(KLServiceDefinition.class);
            KLAiToolDefinition aiServiceDefAnnt = m.getAnnotation(KLAiToolDefinition.class);

            if (null == serviceDefAnnt && null == aiServiceDefAnnt) {
                continue;
            }

            if (m.getName().equalsIgnoreCase(serviceCode)) {
                isFunded = compareJavaMethodToServiceDefinition(serviceDefinition, m);

                if (isFunded) {
                    break;
                }
            }
        }
        if (null == method || !isFunded) {

            throw new Exception("Unable to bind service [" + serviceCode + "] to method on class [" + clazz.getName() + "]");
        }
    }

    private boolean compareJavaMethodToServiceDefinition(ServiceDefinition serviceDefinition, Method method) {
        this.method = method;

        method.setAccessible(true);

        FieldDefinition result = serviceDefinition.getResult();

        if (null != result) {
            resultType = DataType.fromFriendlyName(result.getDataType());
            resultName = result.getCode();
        }

        parameterTypes = method.getParameterTypes();
        int methodParamLen = parameterTypes.length;
        int serviceParametersCount = serviceDefinition.getParameters().size();

        if (methodParamLen == 0) {
            return 0 == serviceParametersCount;
        }

        parameterNames = new String[methodParamLen];
        dataTypes = new DataType[methodParamLen];
        defaultValues = new Object[methodParamLen];

        Annotation[][] parameterAnnotations = method.getParameterAnnotations();
        int argIndex = 0;

        for (Annotation[] annotations : parameterAnnotations) {

            for (Annotation annotation : annotations) {

                if (!(annotation instanceof KLServiceParameter paramAnnotation)) {
                    continue;
                }

                String paramName = paramAnnotation.code();
                parameterNames[argIndex] = paramName;
                dataTypes[argIndex] = DataType.lookup(paramAnnotation.dataType());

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
    public Object processService(Object serviceProvider, KVCollection params) throws Exception {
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
//            LOG.info("ServiceProvider:[{}], methodName:[{}],parameterNames:[{}], params[{}], argList:[{}]", serviceProvider, method.getName(), parameterNames, params, argList);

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
            return retObj;
        }
        if (retObj instanceof Mono<?>) {
            return retObj;
        }
        if (retObj instanceof Flux) {
            return retObj;
        }
        if (retObj instanceof APIResponse<?>) {
            return retObj;
        }
        if (retObj instanceof ToolResult<?> || retObj instanceof McpSchema.ListToolsResult || retObj instanceof McpSchema.CallToolResult) {
            return retObj;
        }

//        if (retObj instanceof Flux) {
//            // Handle Flux<String>
//            Flux<String> flux = (Flux<String>) retObj;
//            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
//
//            flux.subscribe(
//                    // OnNext: Write each string to the output stream
//                    data -> {
//                        try {
//                            byteArrayOutputStream.write(data.getBytes(StandardCharsets.UTF_8));
//                        } catch (Exception e) {
//                            LOG.error("Error writing to output stream", e);
//                        }
//                    },
//                    // onError: Handle errors
//                    error -> {
//                        LOG.error("Error in Flux subscription", error);
//                    },
//                    // onComplete: Close the output stream and create DataSet
//                    () -> {
//                        try {
//                            byteArrayOutputStream.flush();
//                            byte[] bytes = byteArrayOutputStream.toByteArray();
//                            IBasicType returnObject = DataType.convertToPrimitive(bytes, DataType.BYTES);
//
//                            DataSet dataSet = createDataSetFromPrimitive(resultName, returnObject);
//                            // Assuming you have a way to return this DataSet
//                            // For demonstration, we'll just log it
//                            LOG.info("DataSet created from Flux: {}", dataSet);
//                        } catch (Exception e) {
//                            LOG.error("Error handling Flux completion", e);
//                        } finally {
//                            try {
//                                byteArrayOutputStream.close();
//                            } catch (Exception e) {
//                                LOG.error("Error closing output stream", e);
//                            }
//                        }
//                    }
//            );

        if (resultType != DataType.NOTHING) {
            IBasicType returnObject = DataType.convertToPrimitive(retObj, resultType);

            return createDataSetFromPrimitive(resultName, returnObject);
        }

        return new DataSet();
    }

}
