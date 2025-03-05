package com.zb.kl.handlers;

import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

/**
 *  孪生体在其他节点上时，构建RemoteDigitalTwin对象，调用RemoteServiceHandler的internalProcessService方法执行服务
 *
 * @author demo2
 * @since 2019-08-17
 */
@NoArgsConstructor
@Slf4j
public class RemoteServiceHandler extends AbstractServiceHandler {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private String serviceCode;

    @Override
    protected void initializeHandler() {
        //need implement

        throw new UnsupportedOperationException();
    }

    @Override
    public void setServiceName(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    @Override
    protected DataSet internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        RemoteDigitalTwin remoteDigitalTwin = (RemoteDigitalTwin) serviceProvider;

        Map<String, Object> requestParams = Maps.newHashMap();

        for (Map.Entry<String, IBasicType> entry : params.entrySet()) {
            requestParams.put(entry.getKey(), entry.getValue() != null ? entry.getValue().getValue() : null);
        }

        requestParams.put("entityCode", ThreadLocalUtil.getEntityCode());
        requestParams.put("abilityCode", ThreadLocalUtil.getAbilityCode());

        String localHostAddress = NetUtil.getFirstNonLoopbackAddress(true, false);
        String hostAddress = remoteDigitalTwin.getHostAddress();
        if (hostAddress.equals(localHostAddress)) {
            log.error("Remote digital twin host address [{}] equal to local host address [{}]. Please check process.", hostAddress, localHostAddress);

            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                    String.format("Remote digital twin host address [%s] equal to local host address [%s]. Please check process.", hostAddress, localHostAddress));
        }

        String url = hostAddress + ":7667/kunlun/dt/api/entity/" + remoteDigitalTwin.getCode() + "/Services/" + serviceCode;
        String content = objectMapper.writeValueAsString(requestParams);

        log.warn("Prepared remote invoke service, data url [{}] content [{}]", url, content);

        /*2. execute service*/
        String responseStr = HttpUtilities.postWithTrace(url, content);

        log.warn("Remote invoke completed ! response [{}]", responseStr);

        Map<String, Object> responseMap = objectMapper.readValue(responseStr, new TypeReference<>() {
        });

        DataSet serviceResult = new DataSet();
        if (Response.COMMON_SUCCESS == Convert.toInt(responseMap.get("code"))) {

            Map<String, Object> data = (Map<String, Object>) responseMap.get("data");
            JSONObject jsonObject = new JSONObject();

            JSONArray schemaJSONArray = new JSONArray();
            List<Map<String, Object>> schemaMaps = (List<Map<String, Object>>) data.get("schema");
            for (Map<String, Object> schemaMap : schemaMaps) {
                schemaJSONArray.put(schemaMap);
            }
            jsonObject.put("schema", schemaJSONArray);

            JSONArray dataJSONArray = new JSONArray();
            List<Map<String, Object>> dataMaps = (List<Map<String, Object>>) data.get("data");
            for (Map<String, Object> dataMap : dataMaps) {
                dataJSONArray.put(dataMap);
            }
            jsonObject.put("data", dataJSONArray);

            serviceResult = DataSet.fromJSON(jsonObject);
        }

        return serviceResult;
    }
}
