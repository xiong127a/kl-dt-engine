package com.zb.kl.webservice.service.impl;

import cn.hutool.core.convert.Convert;
import com.google.common.collect.Lists;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicBoolean;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import com.zb.kl.util.ResponseToJsonUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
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
public class DigitalTwinApiServiceImpl implements DigitalTwinApiService {
    private static final String ADD_TWIN_ENTITY_SERVICE = "addTwinEntity";
    private static final String HAS_TWIN_ENTITY_SERVICE = "hasTwinEntity";

    private static final List<String> ENTITY_RELATED_SERVICE = List.of("setRelationEntityCode", "getRelationEntityCode");

    private static final String ENTITY_RESOURCE_SERVICE = "DigitalTwinEntityService";

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", twinCode);

            return Response.failure(String.format("Current engine [%s] has no this digitalTwin", twinCode));
        }

        String entityCode;
        boolean isAddEntityReq = ADD_TWIN_ENTITY_SERVICE.equals(serviceCode);
        Object entityCodeObj = params.get("entityCode");
        if (null == entityCodeObj) {
            log.error("Lack entityCode!");
            return Response.failure("Lack entityCode !");
        }
        entityCode = Convert.toStr(entityCodeObj);
        if (isAddEntityReq) {

            if (digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode already exist in Redis! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode already exist in Redis! entityCode = [" + entityCode + "]");
            }
        } else if (HAS_TWIN_ENTITY_SERVICE.equals(serviceCode)) {
            //如果是判断是否有当前实体，直接在此处处理

            DataSet dataSet = new DataSet(new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("result", DataType.BOOLEAN))));
            KVCollection kvCollection = new KVCollection();
            kvCollection.put("result", new BasicBoolean(digitalTwin.hasTwinEntity(entityCode)));
            dataSet.addRow(kvCollection);

            return ResponseToJsonUtil.toJSON(Response.success(dataSet)).toMap();
        } else {

            if (!digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode doesn't exist in Redis! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode doesn't exist in Redis! entityCode = [" + entityCode + "]");
            }
        }

        assert null != entityCode : "Can't found the entity code.";

        String entityDataId = igniteCacheAble.getString(Constant.RELATION_ENTITY_MAPPING_PRE + entityCode);
        if (StringUtils.isBlank(entityDataId)) {

            if (isAddEntityReq) {

                Object entityDataIdObj = params.get("entityDataId");

                if (null == entityDataIdObj) {
                    log.error("Lack entityDataId !");
                    return Response.failure("Lack entityDataId !");
                }

                entityDataId = Convert.toStr(entityDataIdObj);
            }

            if (StringUtils.isBlank(entityDataId)) {

                log.error("Redis Lack entityCode entityDataId relationShip !");
                return Response.failure("Redis Lack entityCode entityDataId relationShip !");
            }

        }

        Object abilityCodeObj = params.get("abilityCode");
        if (null == abilityCodeObj && !ENTITY_RELATED_SERVICE.contains(serviceCode)) {
            log.error("Execute twin service[serviceCode={}] lack abilityCode.", serviceCode);

            return Response.failure(String.format("Execute twin service[serviceCode=%s] lack abilityCode.", serviceCode));
        }

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                .twinCode(twinCode)
                .entityCode(entityCode)
                .entityDataId(entityDataId)
                .build());

        if (null != abilityCodeObj) {
            ThreadLocalUtil.setAbilityCode(Convert.toStr(abilityCodeObj));
        }

        try {
            return invokeDigitalTwinService(params, serviceCode, digitalTwin, entityDataId);
        } finally {
            ThreadLocalUtil.clear();
        }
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
                return Response.failure(String.format("Argument[%s] is required when invoke service[%s] in Resource[%s].", param, serviceCode, resourceName));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("Execute ResourceName [{}] serviceCode [{}] Set Param Error!", serviceCode, e);

                if (e instanceof StatusCodeException sce) {
                    return ResponseToJsonUtil.toJSON(Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg())).toMap();
                }

                return ResponseToJsonUtil.toJSON(Response.failure("Set Param Error !")).toMap();
            }
        }

        try {
            if (ENTITY_RESOURCE_SERVICE.equals(resourceName) && !"entityFind".equals(serviceCode)
                    && !"getRelCodeByRelNameAndEntityCodes".equals(serviceCode)) {
                Object twinCodeObj = params.get("twinCode");
                if (twinCodeObj == null) {
                    return Response.failure("Lack twinCode !");
                }
                String twinCode = twinCodeObj.toString();
                DigitalTwin digitalTwin = digitalTwinManager.getEntity(twinCode);
                if (null == digitalTwin) {
                    log.error("Current engine has no [{}] digitalTwin", twinCode);
                    return Response.failure(String.format("Current engine [%s] has no this digitalTwin", twinCode));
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
                        .build());
            }
            DataSet dataSet = resourceModel.executeService(serviceCode, kvCollection);

            return ResponseToJsonUtil.toJSON(Response.success(dataSet)).toMap();
        } catch (Exception e) {
            log.error("Execute ResourceName [{}] serviceCode [{}] Error!", resourceName, serviceCode, e);
            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute ResourceName [%s] serviceCode [%s] Error. Error reason is [%s]", resourceName, serviceCode, e.getMessage()))).toMap();
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeDatasourceService(Map<String, Object> params, String datasourceInstanceId, String serviceCode) {
        DigitalSystemManager systemManager = DigitalSystemManager.getInstance();

        DigitalSystem<?> digitalSystem = systemManager.getEntity(datasourceInstanceId);
        if (null == digitalSystem) {
            log.error("DataSource [DataSourceInstanceId={}] cannot be null. Please init it first.", datasourceInstanceId);

            throw CommonException.error(String.format("DataSource [DataSourceInstanceId=%s] cannot be null. Please init it first.", datasourceInstanceId));
        }

        KVCollection kvCollection = new KVCollection();
        ServiceDefinition serviceDefinition = digitalSystem.getServiceDefinition(serviceCode);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();
        for (FieldDefinition parameter : parameters) {
            String parameterCode = parameter.getCode();

            try {
                kvCollection.put(parameterCode, DataType.convertToPrimitive(params.get(parameterCode), parameter.getDataType()));
            } catch (Exception e) {
                log.error("Assembly kvCollection parameter error", e);

                throw CommonException.error(String.format("Assembly kvCollection parameter error [Reason=%s].", e.getMessage()));
            }
        }

        try {
            DataSet dataSet = digitalSystem.executeService(serviceCode, kvCollection);

            return ResponseToJsonUtil.toJSON(Response.success(dataSet)).toMap();
        } catch (Exception e) {
            log.error("Execute datasource[DatasourceInstanceId={}] service[ServiceCode={}] error", datasourceInstanceId, serviceCode);

            throw CommonException.error(String.format("Execute datasource[DatasourceInstanceId=%s] service[ServiceCode=%s] error [Reason=%s].", datasourceInstanceId, serviceCode, e.getMessage()));
        }
    }

    private Object invokeDigitalTwinService(Map<String, Object> params, String serviceCode, DigitalTwin digitalTwin, String entityDataId) {

        ServiceDefinition serviceDefinition = digitalTwin.getServiceDefinition(serviceCode);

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
                return Response.failure(String.format("Argument[%s] is required when invoke service[%s] in Entity[%s].", param, serviceCode, entityDataId));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("Execute entityName [{}] serviceCode [{}] set param error!", entityDataId, serviceCode, e);

                if (e instanceof StatusCodeException sce) {
                    return ResponseToJsonUtil.toJSON(Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg())).toMap();
                }

                return ResponseToJsonUtil.toJSON(Response.failure("Set param error !")).toMap();
            }
        }

        try {
            DataSet dataSet = digitalTwin.executeService(serviceCode, kvCollection);

            serviceEvent(digitalTwin, ds, kvCollection, serviceCode, dataSet);

            return ResponseToJsonUtil.toJSON(Response.success(dataSet)).toMap();
        } catch (Exception e) {
            log.error("Execute entityName [{}] serviceCode [{}] error! Error reason is [{}]", entityDataId, serviceCode, e.getMessage(), e);

            return ResponseToJsonUtil.toJSON(Response.failure(String.format("Execute serviceCode [%s] error ! Error reason is [%s]", serviceCode, e.getMessage()))).toMap();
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
