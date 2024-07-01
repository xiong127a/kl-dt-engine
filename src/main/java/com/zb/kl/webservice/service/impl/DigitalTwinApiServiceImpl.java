package com.zb.kl.webservice.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.Response;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.LocalStoreInfo;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.managers.ResourceManager;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.skeleton.ResourceModel;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.kldtcommons.utils.ThreadLocalUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * @date 2024/4/11 15:26
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@RequiredArgsConstructor
@Service
public class DigitalTwinApiServiceImpl implements DigitalTwinApiService {
    private static final String ADD_TWIN_ENTITY_SERVICE = "addTwinEntity";

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode) throws Exception {

        Object abilityCodeObj = params.get("abilityCode");
        if (ObjectUtil.isEmpty(abilityCodeObj)
                || StringUtils.isBlank(twinCode)
                || StringUtils.isBlank(serviceCode)) {

            log.error("Lack abilityCode!");
            return Response.failure("Lack abilityCode !");
        }

        String abilityCode = Convert.toStr(abilityCodeObj);
        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setCode(twinCode);
        inputParam.setAbilityCode(abilityCode);
        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", twinCode);

            return Response.failure(String.format("Current engine [%s] has no this digitalTwin", twinCode));
        }

        if (!DigitalTwinStatus.START.getCode().equals(digitalTwin.getStatus())) {
            log.error("The digitalTwin status = [{}], It's Off-line state  !", digitalTwin.getStatus());

            return Response.failure(String.format("The digitalTwin [%s] status = [%s], It's Off-line state  !", digitalTwin.getStatus(), twinCode));
        }


        String entityCode;
        boolean isAddEntityReq = ADD_TWIN_ENTITY_SERVICE.equals(serviceCode);
        if (isAddEntityReq) {
            Object entityCodeObj = params.get("entityCode");
            if (null == entityCodeObj) {
                log.error("Lack entityCode!");
                return Response.failure("Lack entityCode !");
            }

            entityCode = Convert.toStr(entityCodeObj);
            if (digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode already exist in Redis! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode already exist in Redis! entityCode = [" + entityCode + "]");
            }
        } else {
            Object entityCodeObj = params.get("entityCode");
            if (null == entityCodeObj) {
                log.error("Lack entityCode!");
                return Response.failure("Lack entityCode !");
            }
            entityCode = Convert.toStr(entityCodeObj);

            if (!digitalTwin.hasTwinEntity(entityCode)) {

                log.warn("DigitalTwinEntityCode doesn't exist in Redis! entityCode = [{}]", entityCode);
                return Response.failure("DigitalTwinEntityCode doesn't exist in Redis! entityCode = [" + entityCode + "]");
            }
        }

        assert null != entityCode : "Can't found the entity code.";

        String entityDataId = RedisUtil.getValue(Constant.RELATION_ENTITY_MAPPING_PRE + entityCode);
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

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                .abilityCode(abilityCode)
                .twinCode(twinCode)
                .entityCode(entityCode)
                .entityDataId(entityDataId)
                .build());

        try {
            return invokeDigitalTwinService(params, serviceCode, digitalTwin, entityDataId);
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceCode) {
        ResourceManager resourceManager = ResourceManager.getInstance();

        ResourceModel inputParamResource = new ResourceModel();
        inputParamResource.setCode(resourceName);

        ResourceModel resourceModel = resourceManager.getEntity(inputParamResource);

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
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()).toJSON().toMap();
                }

                return Response.failure("Set Param Error !").toJSON().toMap();
            }
        }

        try {
            DataSet dataSet = resourceModel.executeService(serviceCode, kvCollection);

            return Response.success(dataSet).toJSON().toMap();
        } catch (Exception e) {
            log.error("Execute ResourceName [{}] serviceCode [{}] Error!", resourceName, serviceCode);

            return Response.failure(String.format("Execute ResourceName [%s] serviceCode [%s] Error. Error reason is [%s]", resourceName, serviceCode, e.getMessage())).toJSON().toMap();
        }
    }

    private Object invokeDigitalTwinService(Map<String, Object> params, String serviceCode, DigitalTwin digitalTwin, String entityDataId) {

        ServiceDefinition serviceDefinition = digitalTwin.getServiceDefinition(serviceCode);

        List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();

        KVCollection kvCollection = new KVCollection();
        for (FieldDefinition fieldDefinition : fieldDefinitions) {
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
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()).toJSON().toMap();
                }

                return Response.failure("Set param error !").toJSON().toMap();
            }
        }

        try {
            DataSet dataSet = digitalTwin.executeService(serviceCode, kvCollection);

            return Response.success(dataSet).toJSON().toMap();
        } catch (Exception e) {
            log.error("Execute entityName [{}] serviceCode [{}] error!", entityDataId, serviceCode, e);

            return Response.failure(String.format("Execute serviceCode [%s] error !", serviceCode)).toJSON().toMap();
        }
    }
}
