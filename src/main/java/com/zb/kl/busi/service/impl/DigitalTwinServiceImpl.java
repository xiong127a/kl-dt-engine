package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.dto.RequestParamDto;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.Response;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.digital_system.definition.*;
import com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem;
import com.zb.kl.kldtcommons.digital_system.instance.noah.test.FlightPathAspectModel;
import com.zb.kl.kldtcommons.enums.DigitalTwinStatus;
import com.zb.kl.kldtcommons.managers.AspectModelManager;
import com.zb.kl.kldtcommons.managers.BaseManager;
import com.zb.kl.kldtcommons.managers.DigitalSystemManager;
import com.zb.kl.kldtcommons.managers.DigitalTwinManager;
import com.zb.kl.kldtcommons.metadata.*;
import com.zb.kl.kldtcommons.parser.managers.InternalDigitalSystemManager;
import com.zb.kl.kldtcommons.skeleton.AspectModel;
import com.zb.kl.kldtcommons.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.skeleton.DigitalTwinProperty;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import com.zb.kl.mapper.DigitalTwinMapper;
import com.zb.kl.util.DigitalTwinJsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Resource;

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

    private final DigitalTwinJsonUtil twinJsonUtil;
    private final DigitalTwinMapper digitalTwinMapper;

    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    private final BaseManager<AspectModel, AspectDefinition> aspectModelManager = AspectModelManager.getInstance();

    private final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    @Resource
    private final InternalDigitalSystemManager digitalSystemParser;
    @Value("${digitaltwin.gatewayUrl}")
    private String gatewayUrl;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Response<Object> createDigitalTwin(String processCode, String twinId, String abilityId) {
        String uniquerId = getUniquerId(processCode, twinId, abilityId);

        boolean created = RedisUtil.isMember(Constant.DIGITAL_TWIN_CREATED_PREFIX, uniquerId);

        if (created) {
            log.warn("AbilityId [{}] processCode [{}] TwinId [{}] Already Exist !", abilityId, processCode, twinId);

            return Response.failure("AbilityId [" + abilityId + "] processCode [" + processCode + "] TwinId [" + twinId + "] Already Exist !");
        }

        Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine(twinId);

        TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);
        if (!twinId.equals(twinningDefinition.getId())) {
            log.error("Transfer twinId with define twinId is different ! Transfer TwinId [{}] define TwinId [{}]", twinId, twinningDefinition.getId());

            return Response.failure("Transfer twinId with define twinId is different ! Transfer TwinId [" + twinId + "] define TwinId [" + twinningDefinition.getId() + "]");
        }

        DigitalTwin twin = new DigitalTwin();
        twin.setCenter(abilityId);
        twin.setProcessCode(processCode);
        twin.setName(twinningDefinition.getName());

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twin);
        if (null != digitalTwin) {
            digitalTwin.startDigitalTwin();

            log.info("Digital twin enabled completed !");

            return Response.success("Digital twin enabled completed !");
        }

        List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
        });
        if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
            try {
                buildDigitalSystem(digitalSystemDefinitions);
            } catch (Exception e) {
                log.error("From json define to create DigitalSystem error !", e);

                return Response.failure("From json define to create DigitalSystem error !");
            }
        }

        List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
        });
        if (CollUtil.isNotEmpty(aspectDefinitions)) {
            try {
                buildAspectModels(aspectDefinitions, twinningDefinition);
            } catch (Exception e) {
                log.error("From json define to create AspectModel error !", e);

                return Response.failure("From json define to create AspectModel error !");
            }
        }

        try {
            buildDigitalTwin(processCode, twinningDefinition);
        } catch (Exception e) {
            log.error("From json define to create DigitalTwin error !", e);

            return Response.failure("From json define to create DigitalTwin error !");
        }

        RedisUtil.addSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, uniquerId);

        return Response.success("Create digital twin completed !");
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean preCreateDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            for (Map<String, Object> map : digitalTwinList) {
                Object processCode = map.get("processCode");
                Object twinId = map.get("twinId");
                Object abilityId = map.get("center");

                if (null == abilityId || null == processCode || null == twinId) {
                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Necessary request argument lack !");
                }

                Map<String, Object> digitalTwinDefine = twinJsonUtil.getDigitalTwinDefine("update_" + twinId);

                List<DigitalSystemDefinition> digitalSystemDefinitions = objectMapper.convertValue(digitalTwinDefine.get("system"), new TypeReference<List<DigitalSystemDefinition>>() {
                });
                if (CollUtil.isNotEmpty(digitalSystemDefinitions)) {
                    try {
                        preBuildDigitalSystem(digitalSystemDefinitions);
                    } catch (Exception e) {
                        throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre digital system error !");
                    }
                }

                List<AspectDefinition> aspectDefinitions = objectMapper.convertValue(digitalTwinDefine.get("aspect"), new TypeReference<List<AspectDefinition>>() {
                });
                if (CollUtil.isNotEmpty(aspectDefinitions)) {
                    try {
                        preBuildAspectModels(aspectDefinitions);
                    } catch (Exception e) {
                        throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre aspect model error !");
                    }
                }

                TwinningDefinition twinningDefinition = JSON.parseObject(JSON.toJSONString(digitalTwinDefine.get("twin")), TwinningDefinition.class);
                try {
                    preBuildDigitalTwin(twinningDefinition, String.valueOf(processCode));
                } catch (Exception e) {
                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Pre digital twin error !");
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Pre create digital twin error !");
        }

        return false;
    }

    private void preBuildDigitalTwin(TwinningDefinition twinningDefinition, String processCode) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setProcessCode(processCode);
        digitalTwinManager.preCreateEntity(digitalTwin);
        digitalTwin.preInitializeEntity();
    }

    private void preBuildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(systemDefinition);

            digitalSystemManager.preCreateEntity(digitalSystem);
        }
    }

    private void preBuildAspectModels(List<AspectDefinition> aspectDefinitions) throws Exception {
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            AspectModel aspectModel = aspectModelManager.fromDocument(aspectDefinition);

            aspectModelManager.preCreateEntity(aspectModel);
            aspectModelManager.initializeEntity(aspectModel);
        }
    }

    @Override
    public boolean activeDigitalTwin(List<Map<String, Object>> digitalTwinList) {
        try {
            TwinningDefinition twinningDefinition;
            DigitalTwin digitalTwin = new DigitalTwin();
            NoahDigitalSystem digitalSystem = new NoahDigitalSystem();
            for (Map<String, Object> map : digitalTwinList) {
                Object processCode = map.get("processCode");
                Object twinName = map.get("twinName");
                Object abilityId = map.get("center");

                if (null == processCode || null == twinName || null == abilityId) {
                    log.error("Lack necessary require argument !");

                    throw StatusCodeException.error(StatusCode.E_BAD_REQUEST, "Lack necessary require argument !");
                }

                digitalTwin.setCenter(String.valueOf(abilityId));
                digitalTwin.setProcessCode(String.valueOf(processCode));
                digitalTwin.setName(String.valueOf(twinName));

                //销毁该数字模型关联适配器上的kafka消费者
                DigitalTwin originDigitalTwin = digitalTwinManager.getEntity(digitalTwin);

                 TwinningDefinition originDefinition = originDigitalTwin.getTwinningDefinition();
                for (PropertyBindingDefinition propertyBinding : originDefinition.getPropertyBindings()) {
                    String digitalSystemId = propertyBinding.getDigitalSystemID();

                    if (StrUtil.isNotBlank(digitalSystemId)) {
                        AspectModel originAspect = originDigitalTwin.getAspectModel(propertyBinding.getName());

                        if (originAspect instanceof FlightPathAspectModel) {
                            ((FlightPathAspectModel) originAspect).getAdapter().destroyExecuteService();
                        }
                    }
                }

                DigitalTwin preDigitalTwin = digitalTwinManager.getPreEntity(digitalTwin);

                //替换线上孪生体管理器中的孪生体
                preDigitalTwin.startDigitalTwin();
                digitalTwinManager.replaceEntity(preDigitalTwin);
//                digitalTwinManager.cleanupDigitalTwin(originDigitalTwin);
                originDigitalTwin.cleanupDigitalTwin();

                twinningDefinition = preDigitalTwin.getTwinningDefinition();

                for (PropertyBindingDefinition propertyBinding : twinningDefinition.getPropertyBindings()) {
                    String aspectId = propertyBinding.getAspectId();

                    if (StrUtil.isBlank(aspectId)) {
                        continue;
                    }

                    Optional<DigitalTwinProperty> twinProperty = preDigitalTwin.getPropertyCollection().values().stream()
                            .filter(digitalTwinProperty -> aspectId.equals(digitalTwinProperty.getAspectModel().getId()))
                            .findAny();

                    if (!twinProperty.isPresent()) {
                        log.error("Pre update digital twin lack aspect model !, pre update digital twin = [{}]", JSON.toJSONString(preDigitalTwin));

                        throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR, "Pre update digital twin lack aspect model !, pre update digital twin = " + JSON.toJSONString(preDigitalTwin));
                    }

                    AspectModel inputAspectModel = new AspectModel();
                    inputAspectModel.setId(aspectId);

                    AspectModel originAspectModel = aspectModelManager.getEntity(inputAspectModel);
                    AspectModel preAspectModel = twinProperty.get().getAspectModel();
                    //替换线上数字模型管理器中的数字模型
                    aspectModelManager.replaceEntity(preAspectModel);
                    preAspectModel.initializeSubscriptions();
//                    aspectModelManager.cleanupDigitalTwin(originAspectModel);
                    originAspectModel.cleanupEntity();

                    //设置数字系统实例
                    String digitalSystemId = propertyBinding.getDigitalSystemID();
                    if (StrUtil.isNotBlank(digitalSystemId)) {
                        digitalSystem.setId(digitalSystemId);

                        DigitalSystem preDigitalSystem = digitalSystemManager.getPreEntity(digitalSystem);
                        DigitalSystem originDigitalSystem = digitalSystemManager.getEntity(digitalSystem);

                        preAspectModel.setDigitalTwin(preDigitalTwin);
                        preAspectModel.setDigitalTwinPropertyId(propertyBinding.getId());
                        preAspectModel.setProvider((AbstractDigitalSystemAdapterProvider) preDigitalSystem);

                        //替换线上数字系统管理器中的数字系统实例
                        digitalSystemManager.replaceEntity(preDigitalSystem);
//                        digitalSystemManager.cleanupDigitalTwin(originDigitalSystem);
                        originDigitalSystem.cleanupEntity();
                    }
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Replace product manager error !");
        }

        return false;
    }

    @NotNull
    private String getUniquerId(String processCode, String twinId, String abilityId) {
        return abilityId + "_" + processCode + "_" + twinId;
    }

    private void buildDigitalTwin(String processCode, TwinningDefinition twinningDefinition) throws Exception {
        DigitalTwin digitalTwin = digitalTwinManager.fromDocument(twinningDefinition);

        digitalTwin.setProcessCode(processCode);
        digitalTwinManager.createEntity(digitalTwin);
        digitalTwinManager.initializeEntity(digitalTwin);
        digitalTwin.startDigitalTwin();
    }

    private void buildAspectModels(List<AspectDefinition> aspectDefinitions, TwinningDefinition twinningDefinition) throws Exception {
        AspectModel aspectModel;
        for (AspectDefinition aspectDefinition : aspectDefinitions) {
            aspectModel = new AspectModel();
            aspectModel.setId(aspectDefinition.getId());
            if (aspectModelManager.hasEntity(aspectModel)) {
                continue;
            }

            aspectModel = aspectModelManager.fromDocument(aspectDefinition);

            aspectModelManager.createEntity(aspectModel);
        }
    }

    private void buildDigitalSystem(List<DigitalSystemDefinition> digitalSystemDefinitions) throws Exception {
        for (DigitalSystemDefinition systemDefinition : digitalSystemDefinitions) {
            DigitalSystem inputParam = new NoahDigitalSystem();
            Map<String, Object> digitalSystemConnParam = systemDefinition.getDigitalSystemConnParam();

            Object id = digitalSystemConnParam.get("id");
            Object dbType = digitalSystemConnParam.get("dbType");
            Object connectionParams = digitalSystemConnParam.get("connectionParams");

            if (null == id || null == dbType || null == connectionParams){
                log.error("Digital system definition lack id or dbType or connectionParams !");

                continue;
            }

            inputParam.setId(Convert.toStr(id));

            if (digitalSystemManager.hasEntity(inputParam)) {
                log.warn("digitalSystemManager already had this digitalSystem, definition = {}", systemDefinition);

                continue;
            }

            String dbTypeStr = Convert.toStr(dbType);
            DigitalSystemData digitalSystemData = new DigitalSystemData();

            digitalSystemData.setDigitalSystemCode(dbTypeStr);
            DigitalSystemDefinition digitalSystemDefinition = digitalSystemParser.get(dbTypeStr);
            String digitalSystemPath = digitalSystemDefinition.getSkeleton();
            digitalSystemData.setDigitalSystemPath(digitalSystemPath);
            digitalSystemData.setDigitalSystemConnectionPath(Class.forName(digitalSystemPath).asSubclass(DigitalSystem.class).newInstance().getTypeClass().getName());
            digitalSystemData.setId(Convert.toStr(id));

            systemDefinition.setDigitalSystemData(digitalSystemData);

            DigitalSystem digitalSystem = digitalSystemManager.fromDocument(systemDefinition);
            digitalSystemManager.createEntity(digitalSystem);
        }
    }

    @Override
    public boolean destroyDigitalTwin(String processCode, String twinId, String abilityId) {
        boolean removeSuccess = RedisUtil.removeSetValues(Constant.DIGITAL_TWIN_CREATED_PREFIX, getUniquerId(processCode, twinId, abilityId));
        if (!removeSuccess) {
            log.error("Remove Digital twin from redis failed !");

            return false;
        }

        DigitalTwin inputParam = new DigitalTwin();
        inputParam.setProcessCode(processCode);
        inputParam.setId(twinId);
        inputParam.setCenter(abilityId);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(inputParam);

        if (null == digitalTwin) {
            log.error("DigitalTwin processCode [{}] twinId [{}] no exist !", processCode, twinId);

            return false;
        }

        digitalTwin.setPropertyDefinitionMap(null);
        digitalTwin.setPropertyBindingDefinitionMap(null);
        digitalTwin.setServiceDefinitionMap(null);
        digitalTwin.setServiceImplementationDefinitionMap(null);
        digitalTwin.setPropertyCollection(null);
        digitalTwin.setServiceHandlerCollection(null);

        try {
            digitalTwinManager.deleteEntity(inputParam);
        } catch (Exception e) {
            log.error("Remove Digital twin from Manager failed!", e);

            return false;
        }

        return true;
    }

    @Override
    public boolean updateStatus(String processCode, String twinId, String abilityId, String status) {
        DigitalTwin param = new DigitalTwin();
        param.setProcessCode(processCode);
        param.setId(twinId);
        param.setCenter(abilityId);

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(param);

        if (null != digitalTwin && String.valueOf(DigitalTwinStatus.INITIALIZE_DIGITAL.getCode()).equals(status)) {
            digitalTwin.setStatus(DigitalTwinStatus.DISABLE.getCode());

            return true;
        } else {
            log.error("DigitalTwinService offLineDigitalTwin error ! Digital Twin not exist !");

            return false;
        }
    }

    @Override
    public boolean destroyAspectModel(String aspectModelId) {
        AspectModel param = new AspectModel();
        param.setId(aspectModelId);

        try {
            aspectModelManager.deleteEntity(param);

            return true;
        } catch (Exception e) {
            log.error("destroy aspect model error !", e);

            return false;
        }
    }

    /**
     * 执行孪生体方法
     *
     * @param requestParamDto
     * @return
     */
    @Override
    public Response<String> executeTwinbody(RequestParamDto requestParamDto) {
        String resultStr = null;
        try {
            String twinId = requestParamDto.getTwinId();
            //通过twin尖查询已上线的数字线程code
            List<Long> processCodeList = digitalTwinMapper.getRunningProcessCodeByTwinId(twinId);
            if (CollUtil.isEmpty(processCodeList)) {
                return Response.failure("没有使用该孪生体节点且已上线的数字线程,twinId=" + twinId);
            }
            /**
             *  一个孪生体可能在多个数字线程中编排，查询出后取一条数字线程code进行网关调用
             */
            requestParamDto.setProcessCode(processCodeList.get(0));
            String url = gatewayUrl + "/gateway/invoke";
            log.info("通过网关调用孪生体执行引擎服务开始,url={},入参={}", url, JSON.toJSON(requestParamDto));
            resultStr = HttpUtil.post(url, JSON.toJSONString(requestParamDto));
            JSONObject resultObj = JSONObject.parseObject(resultStr);
            log.info("通过网关调用孪生体执行引擎服务结束,出参={}", resultObj);
            return Response.success(resultStr);
        } catch (Exception e) {
            return Response.failure("执行失败,原因为：" + resultStr);
        }
    }

}
