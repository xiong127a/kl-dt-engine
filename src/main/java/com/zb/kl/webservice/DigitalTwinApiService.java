package com.zb.kl.webservice;

import cn.hutool.core.convert.Convert;
import com.zb.kl.common.Response;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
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

    @PostMapping("/dt/api/entity/{EntityId}/Services/{ServiceName}")
    public Response invoke(@RequestBody Map<String, Object> request, HttpServletRequest r, HttpServletResponse response,
                           @PathVariable("EntityId") String entityId, @PathVariable("ServiceName") String serviceName) {

        log.info("EntityName [{}] ServiceName [{}] Invoke Start", entityId, serviceName);

        BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setId(entityId);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("current engine has no [{}] digitalTwin", entityId);

            throw CommonException.error("current engine has no " + entityId + " digitalTwin");
        }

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
            String value = Convert.toStr(request.get(param));

            try {

                kvCollection.setValue(param, value, DataType.valueOf(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("Execute EntityName [{}] ServiceName [{}] Set Param Error!", entityId, serviceName, e);

                return Response.buildFalse("Set Param Error !");
            }
        }

        try {
            DataSet dataSet = digitalTwin.executeService(serviceName, kvCollection);

            log.warn("Output data = {}", dataSet.getLastRow());

            return Response.buildSuccess(dataSet.getLastRow());
        } catch (Exception e) {
            log.error("Execute EntityName [{}] ServiceName [{}] Error!", entityId, serviceName);

            throw CommonException.error("Execute ServiceName Error!");
        }
    }
}
