package com.zb.kl.handlers;

import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * 订阅处理逻辑中processType为数字线程时，包装成handler类型进行执行
 *
 * @date 2024/10/23 17:59
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class DigitalThreadServiceHandler extends AbstractServiceHandler {
    private Object digitalThreadCode;

    private Object startParams;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void initializeHandler() {
        Map<String, Object> extraInfos = getServiceImpl().getExtraInfos();

        digitalThreadCode = extraInfos.get("digitalThreadCode");
        startParams = extraInfos.get("startParams");
    }

    @Override
    protected DataSet internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        Map<String, Object> requestMap = Maps.newHashMap();
        requestMap.put("abilityCode", ThreadLocalUtil.getAbilityCode());
        requestMap.put("digitalThreadCode", digitalThreadCode);
        requestMap.put("startParams", startParams);

        String responseStr = HttpUtilities.postWithTrace(SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl()
                + "/twin/startDigitalThreadByCode", objectMapper.writeValueAsString(requestMap));

        Map<String, Object> responseMap = objectMapper.readValue(responseStr, new TypeReference<>() {
        });

        if (!"0".equals(Convert.toStr(responseMap.get("code")))) {
            log.error("Request digitalThread[DigitalThreadCode={}] error [ResponseStr={}].", digitalThreadCode, responseStr);

            throw new Exception(String.format("Request digitalThread[DigitalThreadCode=%s] error [ResponseStr=%s].", digitalThreadCode, responseStr));
        }

        return null;
    }
}
