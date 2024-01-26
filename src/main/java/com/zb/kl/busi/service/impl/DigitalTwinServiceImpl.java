package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.constant.Constant;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.metadata.AspectDefinition;
import com.zb.kl.kldtcommons.metadata.BaseModelDefinition;
import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
import com.zb.kl.managers.AspectModelManager;
import com.zb.kl.managers.DigitalTwinManager;
import com.zb.kl.redis.RedisUtil;
import com.zb.kl.skeleton.AspectModel;
import com.zb.kl.skeleton.DigitalTwin;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @date 2024/1/24 16:20
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@RequiredArgsConstructor
@Service
public class DigitalTwinServiceImpl implements DigitalTwinService {
    private final ObjectMapper objectMapper;

    @Override
    public boolean createDigitalTwin(String flowId, String twinId) {
        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (created) {
            log.warn("FlowId [{}] TwinId [{}] Already Exist !", flowId, twinId);

            return true;
        }

        boolean addSuccess = RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);

        if (!addSuccess) {
            log.error("Add FlowId [{}] ,TwinId [{}] To Redis Error !", flowId, twinId);

            return false;
        }

        //todo getJsonDefineById 根据id获取定义jsonArray
        String jsonDefineInfo = json;

        List<Map<String, Object>> jsonDefineList;

        try {
            jsonDefineList = objectMapper.readValue(jsonDefineInfo, new TypeReference<List<Map<String, Object>>>() {
            });
        } catch (JsonProcessingException e) {
            log.error("parse define json error !", e);

            throw CommonException.error("Parse define json error !");
        }

        jsonDefineList.sort(Comparator.comparing(o -> Convert.toStr(o.get("modelType"))));

        for (Map<String, Object> jsonDefine : jsonDefineList) {
            if (!jsonDefine.containsKey(Constant.MODEL_TYPE)) {
                continue;
            }

            if (Constant.ASPECT_MODEL.equals(jsonDefine.get(Constant.MODEL_TYPE))) {
                AspectModelManager aspectModelManager = AspectModelManager.getInstance();

                AspectDefinition aspectDefinition = objectMapper.convertValue(jsonDefine, AspectDefinition.class);
                try {
                    AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

                    aspectModelManager.createEntity(aspectModel);
                    aspectModelManager.initializeEntity(aspectModel);
                    aspectModelManager.initializeDigitalTwin(aspectModel);
                } catch (Exception e) {
                    log.error("From json define to create AspectModel error !", e);
                }

            } else if (Constant.DIGITAL_TWIN.equals(jsonDefine.get(Constant.MODEL_TYPE))) {
                DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();

                TwinningDefinition twinningDefinition = objectMapper.convertValue(jsonDefine, TwinningDefinition.class);
                if (!twinId.equals(twinningDefinition.getId())) {
                    log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

                    return false;
                }

                try {
                    DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

                    digitalTwin.setFlowId(flowId);

                    digitalTwinManager.createEntity(digitalTwin);
                    digitalTwinManager.initializeEntity(digitalTwin);
                    digitalTwinManager.initializeDigitalTwin(digitalTwin);
                } catch (Exception e) {
                    log.error("From json define to create DigitalTwin error !", e);

                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public boolean destroyDigitalTwin(String flowId, String twinId) {
        DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(flowId + twinId);

        if (null == digitalTwin) {
            log.error("FlowId [{}] twinId [{}] no exist !", flowId, twinId);

            return false;
        }

        digitalTwin.setPropertyDefinitionMap(null);
        digitalTwin.setPropertyBindingDefinitionMap(null);
        digitalTwin.setServiceDefinitionMap(null);
        digitalTwin.setServiceImplementationDefinitionMap(null);
        digitalTwin.setPropertyCollection(null);
        digitalTwin.setServiceHandlerCollection(null);

        try {
            digitalTwinManager.deleteEntity(flowId + twinId);
        } catch (Exception e) {
            log.error("Remove Digital twin from Manager failed!", e);

            return false;
        }

        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, flowId + twinId);
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        return true;
    }

    private static final String json = "[{\"serviceImplementations\":[{\"description\":\"获取父节点\",\"name\":\"getParent\",\"processType\":\"java\"},{\"description\":\"Set current property value and timestamp for a property\",\"name\":\"SetPropertyValue\",\"processType\":\"java\"},{\"description\":\"Get template name of the thing\",\"name\":\"GetTemplate\",\"processType\":\"java\"},{\"description\":\"设置数字模型参数\",\"name\":\"getIntPropertyValue\",\"processType\":\"java\"},{\"description\":\"设置数字模型参数\",\"name\":\"getFloPropertyValue\",\"processType\":\"java\"},{\"description\":\"设置数字模型参数\",\"name\":\"getDouPropertyValue\",\"processType\":\"java\"},{\"description\":\"获取父节点的所有服务\",\"name\":\"parentService\",\"processType\":\"java\"},{\"description\":\"求和\",\"name\":\"sumAspectProp\",\"processType\":\"java\"},{\"description\":\"设置数字模型参数\",\"name\":\"setAspectProp\",\"processType\":\"java\"},{\"description\":\"求和\",\"extraInfos\":{\"code\":\"result = thiz.sumAspectProp() + thiz.getDouPropertyValue({\\\"aspect\\\":\\\"aspect2_2\\\", \\\"prop\\\":\\\"doubleProp\\\"})+ thiz.getFloPropertyValue({\\\"aspect\\\":\\\"aspect2_3\\\", \\\"prop\\\":\\\"floatProp\\\" });\"},\"name\":\"sumAll\",\"processType\":\"js\"}],\"description\":\"孪生体\",\"services\":[{\"description\":\"获取父节点\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"getParent\",\"results\":{\"dataType\":\"STRING\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[]},{\"description\":\"Set current property value and timestamp for a property\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"SetPropertyValue\",\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"propertyName\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Aspect model Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"aspectPropName\",\"order\":0},{\"dataType\":\"TIMESTAMP\",\"description\":\"Timestamp in milliseconds that defaults to the current time of the server\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"timestamp\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"value\",\"order\":0}]},{\"description\":\"Get template name of the thing\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"GetTemplate\",\"results\":{\"dataType\":\"STRING\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[]},{\"description\":\"设置数字模型参数\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"getIntPropertyValue\",\"results\":{\"dataType\":\"INT\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"属性名称\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"aspect\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"prop\",\"order\":0}]},{\"description\":\"设置数字模型参数\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"getFloPropertyValue\",\"results\":{\"dataType\":\"FLOAT\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"属性名称\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"aspect\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"prop\",\"order\":0}]},{\"description\":\"设置数字模型参数\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"getDouPropertyValue\",\"results\":{\"dataType\":\"DOUBLE\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"属性名称\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"aspect\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"prop\",\"order\":0}]},{\"description\":\"获取父节点的所有服务\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"parentService\",\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[]},{\"description\":\"求和\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"sumAspectProp\",\"results\":{\"dataType\":\"DOUBLE\",\"description\":\"template\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[]},{\"description\":\"设置数字模型参数\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"setAspectProp\",\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"属性名称\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"aspect\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"prop\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"value\",\"order\":0}]},{\"isLocalOnly\":true,\"description\":\"求和\",\"modelType\":\"Unknown\",\"resultSchema\":\"\",\"lastModifiedTimestamp\":0,\"extraInfos\":{},\"name\":\"sumAll\",\"category\":\"\",\"results\":{\"dataType\":\"DOUBLE\",\"description\":\"\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"sumResult\",\"order\":0},\"parameters\":[]}],\"modelType\":\"DigitalTwin\",\"version\":\"V1\",\"lastModifiedTimestamp\":123456789,\"skeleton\":\"com.zb.kl.skeleton.DigitalTwin1\",\"propertyBindings\":[{\"aspectId\":\"AspectModel1\",\"description\":\"数字模型1\",\"name\":\"aspect1\"},{\"aspectId\":\"Aspect-2\",\"description\":\"数字模型2\",\"name\":\"aspect2\"},{\"aspectId\":\"Aspect-2\",\"description\":\"数字模型2\",\"name\":\"aspect2_2\"},{\"aspectId\":\"Aspect-3\",\"description\":\"数字模型3\",\"name\":\"aspect2_3\"}],\"name\":\"twinbody2\",\"id\":\"DigitalTwin-2\",\"iconUrl\":\"iconUrl\",\"properties\":[{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"DigitalTwin name\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"name\",\"order\":0},{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"DigitalTwin display name\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"displayName\",\"order\":0},{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"DigitalTwin description\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"description\",\"order\":0},{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"Parent name of the DigitalTwin\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"parentName\",\"order\":0},{\"dataType\":\"ASPECT\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"属性1\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"sourceType\":\"DigitalTwin\",\"isPersistent\":false,\"name\":\"aspect1\",\"sourceName\":\"DigitalTwin1\",\"order\":0},{\"dataType\":\"ASPECT\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"属性2\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"sourceType\":\"DigitalTwin\",\"isPersistent\":false,\"name\":\"aspect2\",\"sourceName\":\"DigitalTwin1\",\"order\":0},{\"dataType\":\"ASPECT\",\"isLocalOnly\":true,\"isLogged\":true,\"description\":\"属性2\",\"isPrivate\":true,\"extraInfos\":{},\"isReadOnly\":true,\"extraInfoCollection\":{},\"sourceType\":\"DigitalTwin\",\"isPersistent\":true,\"name\":\"aspect2_2\",\"sourceName\":\"twinbody2\",\"order\":0},{\"dataType\":\"ASPECT\",\"isLocalOnly\":true,\"isLogged\":true,\"description\":\"属性3\",\"isPrivate\":true,\"extraInfos\":{},\"isReadOnly\":true,\"extraInfoCollection\":{},\"sourceType\":\"DigitalTwin\",\"isPersistent\":true,\"name\":\"aspect2_3\",\"sourceName\":\"twinbody2\",\"order\":0}]},{\"serviceImplementations\":[{\"description\":\"Get the value of multiple specified properties\",\"name\":\"GetMultiPropertyValue\",\"processType\":\"java\"},{\"description\":\"Get STRING value for the specified property\",\"name\":\"GetStringPropertyValue\",\"processType\":\"java\"},{\"description\":\"Set current property value and timestamp for a property\",\"name\":\"SetPropertyValue\",\"processType\":\"java\"}],\"description\":\"数字模型3\",\"services\":[{\"description\":\"Get the value of multiple specified properties\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"GetMultiPropertyValue\",\"results\":{\"dataType\":\"DATASET\",\"description\":\"Property values\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Comma-separated property names, and blank for all properties\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"propertyNames\",\"order\":0}]},{\"description\":\"Get STRING value for the specified property\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"GetStringPropertyValue\",\"results\":{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"propertyName\",\"order\":0}]},{\"description\":\"Set current property value and timestamp for a property\",\"modelType\":\"Unknown\",\"lastModifiedTimestamp\":0,\"name\":\"SetPropertyValue\",\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"result\",\"order\":0},\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"propertyName\",\"order\":0},{\"dataType\":\"LONG\",\"description\":\"Timestamp in milliseconds that defaults to the current time of the server\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"timestamp\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfos\":{},\"extraInfoCollection\":{},\"name\":\"value\",\"order\":0}]}],\"modelType\":\"AspectModel\",\"version\":\"V1\",\"lastModifiedTimestamp\":123456789,\"skeleton\":\"com.zb.kl.skeleton.AspectModel\",\"name\":\"Aspect-3\",\"id\":\"Aspect-3\",\"iconUrl\":\"iconUrl\",\"category\":\"几何模型\",\"properties\":[{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"AspectModel name\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"name\",\"order\":0},{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"AspectModel display name\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"displayName\",\"order\":0},{\"dataType\":\"STRING\",\"isLocalOnly\":false,\"isLogged\":false,\"description\":\"AspectModel description\",\"isPrivate\":false,\"extraInfos\":{},\"isReadOnly\":false,\"extraInfoCollection\":{},\"isPersistent\":false,\"name\":\"description\",\"order\":0},{\"dataType\":\"FLOAT\",\"isLocalOnly\":true,\"isLogged\":true,\"description\":\"参数3\",\"isPrivate\":true,\"extraInfos\":{},\"isReadOnly\":true,\"extraInfoCollection\":{},\"sourceType\":\"AspectModel\",\"isPersistent\":true,\"name\":\"floatProp\",\"sourceName\":\"Aspect-3\",\"order\":0}]},{\"category\":\"几何模型\",\"description\":\"数字模型2\",\"iconUrl\":\"iconUrl\",\"id\":\"Aspect-2\",\"lastModifiedTimestamp\":123456789,\"modelType\":\"AspectModel\",\"name\":\"Aspect-2\",\"properties\":[{\"dataType\":\"STRING\",\"description\":\"AspectModel name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"name\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"AspectModel display name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"displayName\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"AspectModel description\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"description\",\"order\":0},{\"dataType\":\"DOUBLE\",\"description\":\"参数2\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":true,\"isLogged\":true,\"isPersistent\":true,\"isPrivate\":true,\"isReadOnly\":true,\"name\":\"doubleProp\",\"order\":0,\"sourceName\":\"Aspect-2\",\"sourceType\":\"AspectModel\"}],\"serviceImplementations\":[{\"description\":\"Get STRING value for the specified property\",\"name\":\"GetStringPropertyValue\",\"processType\":\"java\"},{\"description\":\"Set current property value and timestamp for a property\",\"name\":\"SetPropertyValue\",\"processType\":\"java\"},{\"description\":\"Get the value of multiple specified properties\",\"name\":\"GetMultiPropertyValue\",\"processType\":\"java\"}],\"services\":[{\"description\":\"Get STRING value for the specified property\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"GetStringPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyName\",\"order\":0}],\"results\":{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}},{\"description\":\"Set current property value and timestamp for a property\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"SetPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyName\",\"order\":0},{\"dataType\":\"LONG\",\"description\":\"Timestamp in milliseconds that defaults to the current time of the server\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"timestamp\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"value\",\"order\":0}],\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}},{\"description\":\"Get the value of multiple specified properties\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"GetMultiPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Comma-separated property names, and blank for all properties\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyNames\",\"order\":0}],\"results\":{\"dataType\":\"DATASET\",\"description\":\"Property values\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}}],\"skeleton\":\"com.zb.kl.skeleton.AspectModel\",\"version\":\"V1\"}]";
}
