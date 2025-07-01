package com.zb.kl.busi.service.impl;

import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.google.common.collect.Lists;
import com.zb.kl.busi.service.DigitalTwinApiService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtmetadata.types.basictypes.BasicBoolean;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.skeleton.BaseAspectModel;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwinProperty;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.ParamsVerifyUtil;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import com.zb.kl.service.InitService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * @date 2024/4/11 15:26
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
@Transactional
@DS("igniteBuilder")
public class DigitalTwinApiServiceImpl implements DigitalTwinApiService {
    private static final String ENTITY_RESOURCE_SERVICE = "DigitalTwinEntityService";

    @Resource
    private IgniteCacheAble igniteCacheAble;

    @DS("igniteBuilder")
    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode, String accept, HttpServletResponse response, String format) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("引擎容器中没有孪生体[twinCode={}]实例。", twinCode);
            return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
        }

        Object abilityCodeObj = params.get("abilityCode");
        Object entityCodeObj = params.get("entityCode");

        // 能力中心code为必须参数的服务校验
        if (abilityCodeObj == null && ParamsVerifyUtil.ABILITY_CODE_REQUIRED_SERVICES.contains(serviceCode)) {
            return Response.failure("能力中心[abilityCode]为必须参数。");
        }
        if (entityCodeObj == null && ParamsVerifyUtil.ENTITY_CODE_REQUIRED_SERVICES.contains(serviceCode)) {
            // 实体code为必须参数的服务校验
            return Response.failure("实体[entityCode]为必须参数。");
        }

        Response<?> verified = ParamsVerifyUtil.verifyTwinCode(abilityCodeObj, entityCodeObj, twinCode, igniteCacheAble);
        if (null != verified) {
            return verified;
        }
        LocalStoreInfo.LocalStoreInfoBuilder storeInfoBuilder = LocalStoreInfo.builder()
                .twinCode(twinCode)
                .serviceCode(serviceCode);

        if (null != abilityCodeObj) {
            storeInfoBuilder.abilityCode(abilityCodeObj.toString());
        }
        String entityCode = null;
        if (null != entityCodeObj) {
            entityCode = entityCodeObj.toString();
            storeInfoBuilder.entityCode(entityCode).entityDataId(entityCode);
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(storeInfoBuilder.build());

            boolean isAddEntityReq = ParamsVerifyUtil.ADD_TWIN_ENTITY_SERVICES.contains(serviceCode);
            if (isAddEntityReq) {
                if (digitalTwin.hasTwinEntity(entityCode)) {
                    return Response.failure("实体[" + entityCode + "]已存在");
                }
            } else if (ParamsVerifyUtil.HAS_TWIN_ENTITY_SERVICE.equals(serviceCode)) {
                //如果是判断是否有当前实体，直接在此处处理
                DataSet dataSet = new DataSet(new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("result", DataType.BOOLEAN))));
                KVCollection kvCollection = new KVCollection();
                kvCollection.put("result", new BasicBoolean(digitalTwin.hasTwinEntity(entityCode)));
                dataSet.addRow(kvCollection);

//                return ResponseToJsonUtil.toJSON(Response.success(dataSet));
                return Response.success(dataSet.toJSONFormatMap());
            } else {
                if (!digitalTwin.hasTwinEntity(entityCode)) {
                    return Response.failure("实体[" + entityCode + "]不存在");
                }
            }

            return invokeDigitalTwinService(params, serviceCode, digitalTwin, accept, response, format);
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    /*
    private static final List<String> ADD_TWIN_ENTITY_SERVICES = List.of("addTwinEntity", "addOrganizationEntity");
    private static final String HAS_TWIN_ENTITY_SERVICE = "hasTwinEntity";

    private static final List<String> ENTITY_RELATED_SERVICE = List.of("setRelationEntityCode", "getRelationEntityCode");

    private static final List<String> NOT_NEED_ENTITY_CODE_SERVICES = List.of("filter", "count");

    @DS("igniteBuilder")
    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode, String accept, HttpServletResponse response) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", twinCode);

            return Response.failure(String.format("Current engine [%s] has no this digitalTwin", twinCode));
        }
        verifyTwinCode(params, twinCode);
        *//*
     * 不需要传实体code的场景
     * 边缘端启动时才加载工具智能体
     *//*
        if (NOT_NEED_ENTITY_CODE_SERVICES.contains(serviceCode)
                || ("edge".equals(ymlPropConfig.getIgniteExecuteModel()) && isInstanceOfAny(digitalTwin))
                // 如果是软件本体的向量数据库操作-增删改查服务时，不需要传entityCode
                || (twinCode.equals("Software") && "SERV_manticoreSearch".equals(serviceCode))) {
            Object abilityCodeObj = params.get("abilityCode");
            if (null == abilityCodeObj) {
                log.error("Lack abilityCode!");
                return Response.failure("Lack abilityCode !");
            }
            String abilityCode = Convert.toStr(abilityCodeObj);

            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .abilityCode(abilityCode)
                    .twinCode(twinCode)
                    .serviceCode(serviceCode)
                    .build());
            // MagicAgent 中 executeTask、executeTaskBlock 服务需要entityCode
            if (null != params.get("entityCode")) {
                ThreadLocalUtil.setEntityCode(Convert.toStr(params.get("entityCode")));
            }
            try {
                return invokeDigitalTwinService(params, serviceCode, digitalTwin, null, accept, response);
            } finally {
                ThreadLocalUtil.clear();
            }
        }

        String entityCode;
        boolean isAddEntityReq = ADD_TWIN_ENTITY_SERVICES.contains(serviceCode);
        Object entityCodeObj = params.get("entityCode");
        if (null == entityCodeObj) {
            log.error("Lack entityCode!");
            return Response.failure("请补充能力中心编码[abilityCode]");
        }
        entityCode = Convert.toStr(entityCodeObj);
        if (isAddEntityReq) {

            if (digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode already exist in Ignite cache! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode already exist in Ignite cache! entityCode = [" + entityCode + "]");
            }
        } else if (HAS_TWIN_ENTITY_SERVICE.equals(serviceCode)) {
            //如果是判断是否有当前实体，直接在此处处理

            DataSet dataSet = new DataSet(new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("result", DataType.BOOLEAN))));
            KVCollection kvCollection = new KVCollection();
            kvCollection.put("result", new BasicBoolean(digitalTwin.hasTwinEntity(entityCode)));
            dataSet.addRow(kvCollection);

            return ResponseToJsonUtil.toJSON(Response.success(dataSet));
        } else {

            if (!digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode doesn't exist in Ignite cache! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode doesn't exist in Ignite cache! entityCode = [" + entityCode + "]");
            }
        }

        assert null != entityCode : "Can't found the entity code.";

        String entityDataId = igniteCacheAble.getString(Constant.ENTITY_MAPPING_PRE + entityCode);
        Object abilityCodeObj = params.get("abilityCode");
        if (StringUtils.isBlank(entityDataId)) {
            entityDataId = abilityCodeObj.toString();
//            if (isAddEntityReq) {
//                Object entityDataIdObj = params.get("entityDataId");
//                if (null == entityDataIdObj) {
//                    log.error("Lack entityDataId !");
//                    return Response.failure("Lack entityDataId !");
//                }
//                entityDataId = Convert.toStr(entityDataIdObj);
//            }

            if (StringUtils.isBlank(entityDataId)) {

                log.error("Ignite cache Lack entityCode entityDataId relationShip !");
                return Response.failure("Ignite cache Lack entityCode entityDataId relationShip !");
            }

        }
        if (null == abilityCodeObj && !ENTITY_RELATED_SERVICE.contains(serviceCode)) {
            log.error("Execute twin service[serviceCode={}] lack abilityCode.", serviceCode);

            return Response.failure(String.format("Execute twin service[serviceCode=%s] lack abilityCode.", serviceCode));
        }

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                .twinCode(twinCode)
                .entityCode(entityCode)
                .entityDataId(entityDataId)
                .serviceCode(serviceCode)
                .build());

        if (null != abilityCodeObj) {
            ThreadLocalUtil.setAbilityCode(Convert.toStr(abilityCodeObj));
        }

        try {
            return invokeDigitalTwinService(params, serviceCode, digitalTwin, entityDataId, accept, response);
        } finally {
            ThreadLocalUtil.clear();
        }
    }*/

    /**
     * 判断是否是class类型
     * @param digitalTwin
     * @return
     */
    private boolean isInstanceOfAny(DigitalTwin digitalTwin) {
        Class<?> clazz = digitalTwin.getClass();

        for (Class<?> targetClass : InitService.TOOL_AGENT_CLASSES) {
            if (targetClass.isAssignableFrom(clazz)) {
                return true;
            }
        }

        return false;
    }


    @Override
    public Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceCode) {
        ResourceManager resourceManager = ResourceManager.getInstance();

        ResourceModel resourceModel = resourceManager.getEntity(resourceName);

        ServiceDefinition serviceDefinition = resourceModel.getServiceDefinition(serviceCode);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();

        KVCollection kvCollection = new KVCollection();
        for (FieldDefinition fieldDefinition : parameters) {
            String param = fieldDefinition.getCode();
            Object value = params.get(param);
            if (null == value) {
                value = fieldDefinition.getDefaultValue();
            }

            if (null == value && fieldDefinition.isRequired()) {
                return Response.failure(String.format("执行[resourceName=%s]资源的[serviceCode=%s]服务时[param=%s]参数是必须的。", resourceName, serviceCode, param));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("执行[resourceName={}]资源的[serviceCode={}]服务时，给类型为[dataType={}]的参数[param={}]设置[value={}]值时失败。",
                        resourceName, serviceCode, fieldDefinition.getDataType(), param, value, e);

                if (e instanceof StatusCodeException sce) {
//                    return ResponseToJsonUtil.toJSON(Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()));
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                }

//                return ResponseToJsonUtil.toJSON(Response.failure("Set Param Error !"));
                return Response.failure(String.format("执行[resourceName=%s]资源的[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[param=%s]设置[value=%s]值时失败，失败原因为[reason=%s]。",
                        resourceName, serviceCode, fieldDefinition.getDataType(), param, value, e.getMessage()));
            }
        }

        try {
            if (ENTITY_RESOURCE_SERVICE.equals(resourceName) && ("filter".equals(serviceCode) || "pageFilter".equals(serviceCode) || "count".equals(serviceCode))) {
                String abilityCode = params.get("abilityCode").toString();
                String twinCode = params.get("twinCode").toString();

                ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(twinCode)
                        .serviceCode(serviceCode)
                        .build());
            } else if (ENTITY_RESOURCE_SERVICE.equals(resourceName) && !"entityFind".equals(serviceCode)
                    && !"getRelCodeByRelNameAndEntityCodes".equals(serviceCode) && !"deleteEntity".equals(serviceCode) && !"deleteEntityByFilter".equals(serviceCode)) {
                Object twinCodeObj = params.get("twinCode");
                if (twinCodeObj == null) {
                    return Response.failure("孪生体[twinCode]为必须参数。");
                }
                String twinCode = twinCodeObj.toString();
                DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
                if (null == digitalTwin) {
                    log.error("引擎容器中没有孪生体[twinCode={}]实例", twinCode);
                    return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
                }
                Object abilityCodeObj = params.get("abilityCode");
                Integer entityType = Convert.toInt(params.get("entityType"), 0);
                String entityCode = params.get("entityCode").toString();
                String abilityCode;
                if (entityType == 3) {
                    abilityCode = Constant.PUBLIC_DOMAIN_CODE;
                } else {
                    abilityCode = abilityCodeObj.toString();
                }
                ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(twinCode)
                        .entityCode(entityCode)
                        .entityDataId(entityCode)
                        .serviceCode(serviceCode)
                        .build());
            }

            Object result = resourceModel.executeService(serviceCode, kvCollection);

            if (result instanceof DataSet dataSet) {
//            return ResponseToJsonUtil.toJSON(Response.success(dataSet));
                return Response.success(dataSet.toJSONFormatMap());
            } else if (result instanceof Flux<?> flux) {
                return flux;
            } else {
                return Response.success(result);
            }
        } catch (Exception e) {
            log.error("执行[resourceName={}]资源[serviceCode={}]服务失败", resourceName, serviceCode, e);
//            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute ResourceName [%s] serviceCode [%s] Error. Error reason is [%s]", resourceName, serviceCode, e.getMessage())));
            return Response.failure(String.format("执行[resourceName=%s]资源[serviceCode=%s]服务失败，失败原因是[reason=%s]", resourceName, serviceCode, e.getMessage()));
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeDatasourceService(Map<String, Object> params, String datasourceInstanceId, String serviceCode) {
        DigitalSystemManager systemManager = DigitalSystemManager.getInstance();

        DigitalSystem<?> digitalSystem = systemManager.getEntity(datasourceInstanceId);
        if (null == digitalSystem) {
            log.error("未获取到[{}]数据源实例，请先初始化。", datasourceInstanceId);
            return Response.failure(String.format("未获取到[%s]数据源实例，请先初始化。", datasourceInstanceId));
        }

        KVCollection kvCollection = new KVCollection();
        ServiceDefinition serviceDefinition = digitalSystem.getServiceDefinition(serviceCode);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();
        for (FieldDefinition parameter : parameters) {
            String parameterCode = parameter.getCode();

            Object value = params.get(parameterCode);
            try {
                kvCollection.put(parameterCode, DataType.convertToPrimitive(value, parameter.getDataType()));
            } catch (Exception e) {
                log.error("执行[datasourceInstanceId={}]数据源[serviceCode={}]服务时，给类型为[dataType={}]的参数[parameter={}]设置[value={}]值时失败",
                        datasourceInstanceId, serviceCode, parameter.getDataType(), parameterCode, value, e);

                return Response.failure(String.format("执行[datasourceInstanceId=%s]数据源[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[parameter=%s]设置[value=%s]值时失败，失败原因为[reason=%s]",
                        datasourceInstanceId, serviceCode, parameterCode, parameter.getDataType(), value, e.getMessage()));
            }
        }

        try {
            Object result = digitalSystem.executeService(serviceCode, kvCollection);

            if (result instanceof Flux<?> flux) {
                return flux;
            } else if (result instanceof DataSet dataSet) {
//            return ResponseToJsonUtil.toJSON(Response.success((DataSet) result));
                return Response.success(dataSet.toJSONFormatMap());
            } else {
                return Response.success(result);
            }
        } catch (Exception e) {
            log.error("执行[datasourceInstanceId={}]数据源[serviceCode={}]服务失败", datasourceInstanceId, serviceCode, e);

            return Response.failure(String.format("执行[datasourceInstanceId=%s]数据源[serviceCode=%s]服务失败，失败原因为[reason=%s]",
                    datasourceInstanceId, serviceCode, e.getMessage()));
        }
    }

    @Override
    public Object invokeModelService(Map<String, Object> params, String abilityCode, String twinCode, String entityCode, String propCode, String function) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("引擎容器中没有孪生体[twinCode={}]实例", twinCode);
            return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
        }
        if (!digitalTwin.hasTwinEntity(entityCode)) {
            return Response.failure(String.format("实体[%s]不存在", entityCode));
        }
        BaseAspectModel aspectModel = digitalTwin.getAspect(propCode);
        if (null == aspectModel) {
            return Response.failure(String.format("孪生体[twinCode=%s]属性[propCode=%s]不存在", twinCode, propCode));
        }
        ServiceDefinition serviceDefinition = aspectModel.getServiceDefinition(function);
        if (null == serviceDefinition) {
            return Response.failure(String.format("孪生体[twinCode=%s]属性[propCode=%s]服务[serviceCode=%s]不存在", twinCode, propCode, function));
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .abilityCode(abilityCode)
                    .twinCode(twinCode)
                    .entityCode(entityCode)
                    .entityDataId(entityCode)
                    .serviceCode(function)
                    .build());

            List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();

            KVCollection kvCollection = new KVCollection();
            for (FieldDefinition fieldDefinition : fieldDefinitions) {
                String param = fieldDefinition.getCode();
                Object value = params.get(param);
                if (null == value) {
                    value = fieldDefinition.getDefaultValue();
                }

                if (null == value && fieldDefinition.isRequired()) {
                    return Response.failure(String.format("执行孪生体[twinCode=%s]的[serviceCode=%s]服务时，[paramCode=%s]为必须参数。", twinCode, function, param));
                }

                try {
                    kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
                } catch (Exception e) {
                    log.error("执行孪生体[twinCode={}]上模型[aspectModel={}]的[serviceCode={}]服务时，给类型为[dataType={}]的参数[paramCode={}]设置值[value={}]失败",
                            twinCode, aspectModel.getCode(), function, fieldDefinition.getDataType(), param, value, e);

                    if (e instanceof StatusCodeException sce) {
//                        return ResponseToJsonUtil.toJSON(Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()));
                        return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                    }

//                    return ResponseToJsonUtil.toJSON(Response.failure("参数设置失败，请检查输入格式"));
                    return Response.failure(String.format("执行孪生体[twinCode=%s]上模型[aspectModel=%s]的[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[paramCode=%s]设置值[value=%s]失败，失败原因为[reason=%s]",
                            twinCode, aspectModel.getCode(), function, fieldDefinition.getDataType(), param, value, e.getMessage()));
                }
            }

            try {
                Object dataSet = aspectModel.executeService(function, kvCollection);

                if (dataSet instanceof DataSet dataSetResult) {
//                    return ResponseToJsonUtil.toJSON(Response.success(dataSet));
                    return Response.success(dataSetResult.toJSONFormatMap());
                } else if (dataSet instanceof Flux<?> flux) {
                    return flux;
                } else {
                    return Response.success(dataSet);
                }
            } catch (Exception e) {
                log.error("执行孪生体[twinCode={}]上模型[aspectModel={}]的[serviceCode={}]服务时失败", twinCode, aspectModel.getCode(), function, e);
//                return ResponseToJsonUtil.toJSON(Response.failure("服务执行失败"));
                return Response.failure(String.format("执行孪生体[twinCode=%s]上模型[aspectModel=%s]的[serviceCode=%s]服务时失败,失败原因为[reason=%s]",
                        twinCode, aspectModel.getCode(), function, e.getMessage()));
            }
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    private Object invokeDigitalTwinService(Map<String, Object> params, String serviceCode, DigitalTwin digitalTwin, String accept, HttpServletResponse response, String format) {
        Object dataSet = null;
        Object propertyCodeObj = params.get("propertyCode");
        ServiceDefinition serviceDefinition = null;
        if (propertyCodeObj != null) {
            DigitalTwinProperty twinProperty = digitalTwin.internalGetProperty(propertyCodeObj.toString());
            if (twinProperty != null && twinProperty.getAspectModel() != null) {
                serviceDefinition = twinProperty.getAspectModel().getServiceDefinition(serviceCode);
            }
        } else {
            serviceDefinition = digitalTwin.getServiceDefinition(serviceCode);
        }
        if (serviceDefinition == null) {
            if (propertyCodeObj == null) {
                return Response.failure(String.format("孪生体中[twinCode=%s]中[serviceCode=%s]服务未初始化完成，请在管理中心重新编辑该孪生体并保存，必要时可以监控后台日志。",
                        digitalTwin.getCode(), serviceCode));
            }

            return Response.failure(String.format("孪生体中[twinCode=%s]中属性[propCode=%s]上[serviceCode=%s]服务未初始化完成，请在管理中心重新编辑该孪生体并保存，必要时可以监控后台日志。",
                    digitalTwin.getCode(), propertyCodeObj, serviceCode));
        }
        List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();
        KVCollection kvCollection = new KVCollection();
        DataSchemaDefinition ds = new DataSchemaDefinition();
        for (FieldDefinition fieldDefinition : fieldDefinitions) {
            ds.addFieldDefinition(fieldDefinition);
            String param = fieldDefinition.getCode();
            Object value = params.get(param);
            if (null == value) {
                value = fieldDefinition.getDefaultValue();
            }

            if (null == value && fieldDefinition.isRequired()) {
                return Response.failure(String.format("执行孪生体[twinCode=%s]中[serviceCode=%s]服务时，[param=%s]为必须参数，请补充该参数。",
                        digitalTwin.getCode(), serviceCode, param));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("执行孪生体[twinCode={}]的[serviceCode={}]服务时，给类型为[dataType={}]的参数[paramCode={}]设置值[value={}]失败。",
                        digitalTwin.getCode(), serviceCode, fieldDefinition.getDataType(), param, value, e);
                if (e instanceof StatusCodeException sce) {
//                    return ResponseToJsonUtil.toJSON(Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()));
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                }

//                return ResponseToJsonUtil.toJSON(Response.failure("Set param error !"));
                return Response.failure(String.format("执行孪生体[twinCode=%s]的[serviceCode=%s]服务时失败，失败原因为[reason=%s]。",
                        digitalTwin.getCode(), serviceCode, e.getMessage()));
            }
        }

        try {
            if (propertyCodeObj != null) {
                DigitalTwinProperty twinProperty = digitalTwin.internalGetProperty(propertyCodeObj.toString());
                if (twinProperty != null && twinProperty.getAspectModel() != null) {
                    dataSet = twinProperty.getAspectModel().executeService(serviceCode, kvCollection);
                }
            } else {
                dataSet = digitalTwin.executeService(serviceCode, kvCollection);
                if (dataSet instanceof DataSet d) {
                    serviceEvent(digitalTwin, ds, kvCollection, serviceCode, d);
                }
            }

            if (dataSet instanceof DataSet dataSetResult) {
                if ("true".equals(format)) {
                    return Response.success(dataSetResult.toJSONFormatMap());
                }
                return Response.success(dataSetResult.toJSON().toMap());
//                return ResponseToJsonUtil.toJSON(Response.success(dataSet));
            } else if (dataSet instanceof Mono<?> mono) {
                return APIResponse.success(mono.block());
            } else if (dataSet instanceof Flux<?> flux) {
                if (MediaType.TEXT_EVENT_STREAM_VALUE.equals(accept)) {
                    return flux;
                }

                response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
                response.setCharacterEncoding("UTF-8");
                flux.subscribe(item -> {
                    try {
                        String data = item.toString();
                        data += "\n";
                        log.info("此处被执行过+++++++++++++++++++++++++,订阅消息！！！，消息内容为:{}", JSONObject.toJSONString(data));
//                        System.out.println(data);
                        response.getWriter().write(data);
                        response.getWriter().flush();
                    } catch (IOException e) {
                        log.error("Error writing to response", e);
                    }
                }, e -> {
                    log.error("Error in flux stream", e);
                    try {
                        response.getWriter().write("Error: " + e.getMessage());
                        response.getWriter().flush();
                    } catch (IOException ioe) {
                        log.error("Error writing error message to response", ioe);
                    }
                }, () -> {
                    try {
                        response.getWriter().close();
                    } catch (IOException e) {
                        log.error("Error closing response writer", e);
                    }
                });

                return null;
            } else if (dataSet instanceof APIResponse<?> apiResponse) {
                return JSON.toJSON(apiResponse);
            } else {
                return Response.success(dataSet);
            }
            /*if (dataSet instanceof APIResponse<?> apiResponse) {
                //此处用fastjson转一下是因为org.json.JSONObject不支持序列化APIResponse,会将data中元素转为"empty": false,fastjson没有这个问题
                APIResponse apiResponse = (APIResponse) dataSet;
                return JSON.toJSON(apiResponse);
            }
            if (dataSet instanceof McpSchema.ListToolsResult || dataSet instanceof McpSchema.CallToolResult) {
                return Response.success(dataSet);
            }
            return null;*/
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]中[serviceCode={}]服务失败。", digitalTwin.getCode(), serviceCode, e);
//            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute serviceCode [%s] error ! Error reason is [%s]", serviceCode, e.getMessage())));
            return Response.failure(String.format("执行孪生体[twinCode=%s]中[serviceCode=%s]服务失败，失败原因[reason=%s]。", digitalTwin.getCode(), serviceCode, e.getMessage()));
        }
    }

    public void serviceEvent(DigitalTwin twin, DataSchemaDefinition ds, KVCollection kvList, String serviceCode, DataSet dataSet) {
        // 触发事件
        DataSet paramDS = new DataSet();
        paramDS.setSchema(ds);
        paramDS.addRow(kvList);
        twin.twinEntityServiceEvent(twin.getCode(), serviceCode, paramDS, dataSet);
    }
}
