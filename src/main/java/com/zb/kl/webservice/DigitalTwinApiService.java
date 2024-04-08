package com.zb.kl.webservice;

import cn.hutool.core.convert.Convert;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Response;
import com.zb.kl.kldtcommons.common.RedisKeyConstant;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.LocalStoreInfo;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.kldtcommons.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * @date 2024/1/26 17:03
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体API服务
 **/

@Slf4j
@RestController
@RequiredArgsConstructor
public class DigitalTwinApiService {
    private final DigitalTwinService digitalTwinService;

    private static DigitalTwinEntityMapper2 digitalTwinEntityMapper;

    static {
        try {
            digitalTwinEntityMapper = (DigitalTwinEntityMapper2) Class.forName("com.zb.kl.mapper.DigitalTwinEntityMapperImpl").newInstance();
        } catch (Exception e) {
            log.error("Initialize digitalTwinEntityMapper error !");
        }
    }

    @PostMapping("/dt/api/entity/{DigitalTwin}/Services/{ServiceName}")
    public Object invoke(@RequestBody Map<String, Object> request, HttpServletRequest r, HttpServletResponse response,
                         @PathVariable("DigitalTwin") String dtId, @PathVariable("ServiceName") String serviceName) {

        //todo dtId 改为 dtName
        log.info("DigitalTwin [{}] ServiceName [{}] Invoke Start", dtId, serviceName);

        BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setId(dtId);

        Object flowId = request.get("flowId");
        Object center = request.get("center") == null ? "15" : request.get("center");
        inputParam.setCenter(String.valueOf(center));
        if (null != flowId) {
            inputParam.setFlowId(Convert.toStr(flowId));
        }

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", dtId);

            return Response.failure("current engine has no this digitalTwin");
        }

        if (!DigitalTwinStatus.START.getCode().equals(digitalTwin.getStatus())) {
            log.error("The digitalTwin is null or digitalTwin status = [{}], no provide outside service !", digitalTwin.getStatus());

            return Response.failure("The digitalTwin is null or digitalTwin no provide outside service !");
        }

        Object entityIdObj = request.get("entityId");
        if (null == entityIdObj) {
            log.error("Lack entityId info !");

            return Response.failure("Lack entityId info !");
        }

        String entityId = (String) entityIdObj;
        String digitalSystemEntityId;

        if (RedisUtil.hasKey(entityId)) {
            //获取数字系统孪生体实体id
            digitalSystemEntityId = RedisUtil.getValue(entityId);
        } else {
            if (null == digitalTwinEntityMapper) {
                log.error("digitalTwinEntityMapper is null !");

                return Response.failure("Initialize digitalTwinEntityMapper error !");
            }

            digitalSystemEntityId = digitalTwinEntityMapper.getDigitalSystemEntityId(entityId);

            RedisUtil.addValue(entityId, digitalSystemEntityId, Duration.ofDays(1));
        }

        if (!RedisUtil.isMember(RedisKeyConstant.DIGITAL_TWIN_ENTITY_ID, digitalSystemEntityId)) {
            log.error("No have this [{}] digitalTwinEntityId !", entityId);

            return Response.failure(String.format("No have this [%s] digitalTwinEntityId !", entityId));
        }

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder().
                entityId(digitalSystemEntityId).
                digitalTwinName(dtId).
                build());

        try {
            //todo 暂时注释
        /*if (!digitalTwin.isOutsideService()){
            log.warn("current digital [{}] twin not provide outside service", entityId);

            throw CommonException.error("current digital " + entityId+" twin not provide outside service");
        }*/

            ServiceDefinition serviceDefinition = digitalTwin.getServiceDefinition(serviceName);

            List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();

            KVCollection kvCollection = new KVCollection();
            for (FieldDefinition fieldDefinition : fieldDefinitions) {

                String param = fieldDefinition.getName();
                Object value = request.get(param);
                if (null == value) {
                    value = fieldDefinition.getDefaultValue();
                }

                if (null == value && fieldDefinition.isRequired()) {

                    return Response.failure(String.format("Argument[%s] is required when invoke service[%s] in Entity[%s].", param, serviceName, digitalSystemEntityId));
                }

                try {
                    kvCollection.setValue(param, value, DataType.valueOf(fieldDefinition.getDataType()));
                } catch (Exception e) {

                    log.error("Execute EntityName [{}] ServiceName [{}] Set Param Error!", digitalSystemEntityId, serviceName, e);

                    if (e instanceof StatusCodeException) {
                        StatusCodeException sce = (StatusCodeException) e;
                        return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg()).toJSON().toMap();
                    }

                    return Response.failure("Set Param Error !").toJSON().toMap();
                }
            }

            try {
                DataSet dataSet = digitalTwin.executeService(serviceName, kvCollection);

                return Response.success(dataSet).toJSON().toMap();
            } catch (Exception e) {
                log.error("Execute EntityName [{}] ServiceName [{}] Error!", digitalSystemEntityId, serviceName);

                return Response.failure("Execute ServiceName Error!").toJSON().toMap();
            }
        } finally {
            ThreadLocalUtil.clear();
        }
    }
}
