package com.zb.kl.webservice.service.impl;

import cn.hutool.core.convert.Convert;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.Response;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.LocalStoreInfo;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.managers.ResourceManager;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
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
import org.springframework.stereotype.Service;

import java.time.Duration;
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

    private static DigitalTwinEntityMapper2 digitalTwinEntityMapper;

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    static {
        try {
            digitalTwinEntityMapper = (DigitalTwinEntityMapper2) Class.forName("com.zb.kl.mapper.DigitalTwinEntityMapperImpl").getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            log.error("Initialize digitalTwinEntityMapper error !");
        }
    }

    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String dtName, String serviceName) {
        Object entityIdObj = params.get("entityId");
        Object abilityId = params.get("abilityId");
        if ((null == entityIdObj && !ADD_TWIN_ENTITY_SERVICE.equals(serviceName)) || null == abilityId) {
            log.error("Lack entityId or abilityId !");

            return Response.failure("Lack entityId or abilityId !");
        }

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setName(dtName);
        inputParam.setAbilityCenterCode(String.valueOf(abilityId));

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", dtName);

            return Response.failure(String.format("Current engine [%s] has no this digitalTwin", dtName));
        }

        if (!DigitalTwinStatus.START.getCode().equals(digitalTwin.getStatus())) {
            log.error("The digitalTwin status = [{}], It's Off-line state  !", digitalTwin.getStatus());

            return Response.failure(String.format("The digitalTwin [%s] status = [%s], It's Off-line state  !", digitalTwin.getStatus(), dtName));
        }

        String digitalSystemEntityId;
        if (null != entityIdObj) {
            String entityId = Convert.toStr(entityIdObj);
            if (RedisUtil.hasKey(Constant.RELATION_ENTITY_MAPPING_PRE + entityId)) {

                //获取数字系统孪生体实体id
                digitalSystemEntityId = RedisUtil.getValue(Constant.RELATION_ENTITY_MAPPING_PRE + entityId);
            } else {
                log.error("Redis Lack entityId digitalSystemEntityId relationShip !");

                return Response.failure("Redis Lack entityId digitalSystemEntityId relationShip !");
            }
        } else {
            //如果是调用手动添加实体方法,库里不会有实体id跟数据id关联关系,从请求中获取
            Object digitalSystemEntityIdObj = params.get("digitalSystemEntityId");

            if (null == digitalSystemEntityIdObj) {
                log.error("Lack digitalSystemEntityId !");

                return Response.failure("Lack digitalSystemEntityId !");
            }

            digitalSystemEntityId = Convert.toStr(digitalSystemEntityIdObj);
        }

        return executeService(params, serviceName, digitalTwin, digitalSystemEntityId);
    }

    @Override
    public Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceName) {
        ResourceManager resourceManager = ResourceManager.getInstance();

        ResourceModel inputParamResource = new ResourceModel();
        inputParamResource.setName(resourceName);

        ResourceModel resourceModel = resourceManager.getEntity(inputParamResource);

        ServiceDefinition serviceDefinition = resourceModel.getServiceDefinition(serviceName);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();

        KVCollection kvCollection = new KVCollection();
        for (FieldDefinition fieldDefinition : parameters) {
            String param = fieldDefinition.getName();
            Object value = params.get(param);
            if (null == value) {
                value = fieldDefinition.getDefaultValue();
            }

            if (null == value && fieldDefinition.isRequired()) {
                return Response.failure(String.format("Argument[%s] is required when invoke service[%s] in Resource[%s].", param, serviceName, resourceName));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("Execute ResourceName [{}] ServiceName [{}] Set Param Error!", serviceName, e);

                if (e instanceof StatusCodeException sce) {
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()).toJSON().toMap();
                }

                return Response.failure("Set Param Error !").toJSON().toMap();
            }
        }

        try {
            DataSet dataSet = resourceModel.executeService(serviceName, kvCollection);

            return Response.success(dataSet).toJSON().toMap();
        } catch (Exception e) {
            log.error("Execute ResourceName [{}] ServiceName [{}] Error!", resourceName, serviceName);

            return Response.failure("Execute ServiceName Error!").toJSON().toMap();
        }
    }

    private Object executeService(Map<String, Object> params, String serviceName, DigitalTwin digitalTwin, String digitalSystemEntityId) {
        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .entityId((String) params.get("entityId"))
                    .twinCode(digitalTwin.getName())
                    .entityDataId(digitalSystemEntityId)
                    .abilityCenterCode(digitalTwin.getAbilityCenterCode())
                    .build());

            ServiceDefinition serviceDefinition = digitalTwin.getServiceDefinition(serviceName);

            List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();

            KVCollection kvCollection = new KVCollection();
            for (FieldDefinition fieldDefinition : fieldDefinitions) {
                String param = fieldDefinition.getName();
                Object value = params.get(param);
                if (null == value) {
                    value = fieldDefinition.getDefaultValue();
                }

                if (null == value && fieldDefinition.isRequired()) {
                    return Response.failure(String.format("Argument[%s] is required when invoke service[%s] in Entity[%s].", param, serviceName, digitalSystemEntityId));
                }

                try {
                    kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
                } catch (Exception e) {
                    log.error("Execute EntityName [{}] ServiceName [{}] Set Param Error!", digitalSystemEntityId, serviceName, e);

                    if (e instanceof StatusCodeException sce) {
                        return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()).toJSON().toMap();
                    }

                    return Response.failure("Set Param Error !").toJSON().toMap();
                }
            }

            try {
                DataSet dataSet = digitalTwin.executeService(serviceName, kvCollection);

                return Response.success(dataSet).toJSON().toMap();
            } catch (Exception e) {
                log.error("Execute EntityName [{}] ServiceName [{}] Error!", digitalSystemEntityId, serviceName, e);

                return Response.failure(String.format("Execute serviceName [%s] error !", serviceName)).toJSON().toMap();
            }
        } finally {
            ThreadLocalUtil.clear();
        }
    }
}
