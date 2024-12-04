package com.zb.kl.handlers;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.dto.RuleObject;
import com.zb.kl.kldtcommons.entity.dto.RuleResult;
import com.zb.kl.kldtcommons.rule.RuleTextObject;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicDataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.DataSetInstanceFactory;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.handlers.adapters.DtDataSetAdapter;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import org.json.JSONArray;
import org.json.JSONObject;
import org.kie.api.definition.KiePackage;
import org.kie.api.definition.type.FactType;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.kie.internal.utils.KieHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

import static org.kie.api.io.ResourceType.DRL;


/**
 *  Drools 规则处理器
 *
 */
@Component
public class DroolsServiceHandler extends AbstractServiceHandler {
    private static final Logger LOG = LoggerFactory.getLogger(DroolsServiceHandler.class);
    //条件、结果项里用到的孪生体属性
    private final List<RuleTextObject> allTextObjectList = new ArrayList<>();
    //结果项里用到的孪生体属性
    private final Map<String, RuleTextObject> thenTextObjectMap = new HashMap<>();
    private String droolsContent;
    //规则用到的属性
    private Map<String, Map<String, Object>> ruleTextObjectMap;
    private String serviceImplName;

    @Override
    protected void initializeHandler() {
        /**
         * drools内容，从extraInfos中的code中取
         */
        LOG.info("规则服务名称={}", getServiceImpl().getName());
        String serviceId = getServiceImpl().getId();
        this.droolsContent = (String) getServiceImpl().getExtraInfos().get("code");
        String droolsRuleTextObjStr = (String) getServiceImpl().getExtraInfos().get("drools_rule_text_obj");
        //List<Object> propertyStrList = RedisUtil.range(Constant.RULE_PROPERTY_RELATION.concat(String.valueOf(serviceId)), 0, -1);
        if (!"null".equalsIgnoreCase(droolsRuleTextObjStr) && CharSequenceUtil.isNotEmpty(droolsRuleTextObjStr)) {
            this.ruleTextObjectMap = JSON.parseObject(droolsRuleTextObjStr, Map.class);
            for (Map.Entry<String, Map<String, Object>> entry : ruleTextObjectMap.entrySet()) {
                String key = entry.getKey();
                Map<String, Object> valueMap = entry.getValue();
                RuleTextObject ruleTextObject = BeanUtil.mapToBean(valueMap, RuleTextObject.class, true);
                if ("then".equals(ruleTextObject.getItemRange())) {
                    thenTextObjectMap.put(key, ruleTextObject);
                }
                allTextObjectList.add(ruleTextObject);
            }
        }
        LOG.info("条件项用到的属性whenTextObjectList={}", JSON.toJSON(allTextObjectList));
        LOG.info("结果项用到的属性thenTextObjectMap={}", JSON.toJSON(thenTextObjectMap));

        this.serviceImplName = getServiceImpl().getName();

    }

    /**
     * 处理逻辑
     * @param serviceProvider
     * @param params
     * @return
     * @throws Exception
     */
    @Override
    protected DataSet internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        DataSet result = new DataSet();
        try {

            if (null == serviceProvider) {
                LOG.info("无serviceProvider");
                return null;
            }

            ServiceDefinition serviceDefinition = serviceProvider.getServiceDefinition(serviceImplName);
            //服务id
            String serviceId = serviceDefinition.getId();
            //孪生体
            DigitalTwin digitalTwin = (DigitalTwin) serviceProvider;

            /* execute drools*/
            //获取组装规则执行所需入参
            Map<String, Object> paramMap = new HashMap<>();
            if (CollUtil.isNotEmpty(allTextObjectList)) {
                for (RuleTextObject ruleTextObject : allTextObjectList) {
//                    String abilityCode = digitalTwin.getAbilityCode();
                    String relationCode = ruleTextObject.getRelationCode();
                    String twinName = ruleTextObject.getTwinName();
                    String propertyName = ruleTextObject.getPropertyName();
                    String aspectPropName = ruleTextObject.getAspectPropName();
                    //规则的key：【孪生体名称】_【属性面】_【属性】
                    String nodeCode = relationCode + "_" + twinName + "_" + propertyName + "_" + aspectPropName;
                    //TODO 调用当前孪生体时使用下面方法
                    //serviceProvider.executeService("")

                    try {
                        //查关联孪生体的属性值
                        KVCollection kvCollection = new KVCollection();
                        kvCollection.put("propertyName", new BasicString(propertyName));
                        kvCollection.put("aspectPropertyNames", new BasicString(aspectPropName));
                        DataSet dataSet = null;
                        try {
                            dataSet = digitalTwin.executeRelationTwinService(twinName, "getAspectValues", kvCollection, relationCode);
                        } catch (StatusCodeException e) {
                            LOG.info("孪生体【{}】的属性面【{}】的属性【{}】没有值", twinName, propertyName, aspectPropName);
                        }
                        //出参结构：{"schema":[{"dataType":"DOUBLE","name":"height","description":"height","order":0}],"data":[{"height":8848}]}
                        LOG.info("调用twin.executeService的getAspectValues从孪生体【{}】-【{}】-【{}】取值,入参kvCollection={},结果={}",
                                twinName, propertyName, aspectPropName, JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
                        if (dataSet != null) {
                            JSONObject twinResultJsonObj = dataSet.toJSON();
                            if (twinResultJsonObj != null) {
                                //1.dataset结构
                                JSONArray datasetArr = twinResultJsonObj.getJSONArray("data");
                                JSONObject obj = datasetArr.getJSONObject(0);
                                if (obj.has(aspectPropName) && obj.get(aspectPropName) != null) {
                                    //组装规则执行入参
                                    paramMap.put(nodeCode, obj.get(aspectPropName));
                                }
                            }
                        }
                    } catch (Exception e) {
                        LOG.error("调用twin.executeService取值异常,e={}", e);
                    }
                }
            }
            //将入参中的空串替换成null
            for (Map.Entry<String, Object> entry : paramMap.entrySet()) {
                if (ObjectUtil.isEmpty(entry.getValue())) {
                    paramMap.replace(entry.getKey(), null);
                }
            }
            // TODO 测试数据
            /*paramMap.put("demo_twin_flightPath_longitude", 100.0d);
            paramMap.put("demo_twin_flightPath_latitude", 200.0d);
            paramMap.put("ck_0421_2_ck_0421_1_prop1_height", 7777);*/

            //规则执行参数,com.drools.actuator.model.dto.RuleObject
            RuleObject ruleObject = new RuleObject(paramMap);
            Map<String, Object> resMap = new HashMap<>();
            //规则执行结果,注意RuleResult包路径,Drools中用的是com.drools.actuator.model.dto.RuleResult
            RuleResult ruleResult = new RuleResult();
            //生成drools会话
            KieContainer kieContainer = new KieHelper().addContent(droolsContent, DRL).getKieContainer();
            KieSession kieSession = kieContainer.newKieSession();
            try {
                //设置日志和spring容器
                kieSession.insert(LOG);
                //kieSession.insert(applicationContext);
                //根据参数生成动态fact对象
                generateDynamicParam(kieSession, ruleObject);
                //入参
                kieSession.insert(ruleObject);
                kieSession.insert(resMap);//存放出参
                //出参
                kieSession.insert(ruleResult);
                kieSession.fireAllRules();
            } catch (Exception e) {
                LOG.error("规则执行异常,原因={}", e);
            } finally {
                //关闭链接
                kieSession.dispose();
            }
            LOG.info("规则执行结果={}", JSON.toJSON(ruleResult.getData()));
            //规则执行结果为空时直接返回
            if (ruleResult.getData() == null) {
                LOG.info("规则未执行出结果");
                return null;
            }

            //服务定义
            FieldDefinition resultDef = serviceDefinition.getResult();
            //规则执行结果
            Map<String, Object> resultDataMap = (Map<String, Object>) ruleResult.getData();
            for (Map.Entry<String, Object> entry : resultDataMap.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (value == null) {
                    continue;
                }
                //如果是孪生体属性的话，需要动态赋值
                if (thenTextObjectMap.containsKey(key)) {
                    RuleTextObject ruleTextObject = thenTextObjectMap.get(key);
                    /**
                     * 给孪生体属性赋值
                     */
                    setValue(serviceProvider, ruleTextObject, String.valueOf(value));
                }
            }
            //为结果赋值,转成DATASET结构，结果未定义或不为NOTHING时
            if (null != resultDef || DataType.NOTHING != DataType.fromFriendlyName(resultDef.getDataType())) {
                String resultName = resultDef.getName();
                Object resultValue = resultDataMap.get(resultName);
                if (!(resultValue instanceof DtDataSetAdapter) && !(resultValue instanceof DataSet)) {
                    return convertToDatasetResult(result, resultDef);
                }
            }

        } catch (Exception e) {
            LOG.error("drools执行异常,e={}", e);
        }
        return result;
    }

    private DataSet convertToDatasetResult(Object result, FieldDefinition resultDefinition) throws Exception {
        if (null == resultDefinition) {
            return null;
        }

        DataSet itResult = DataSetInstanceFactory.createDataSetFromFieldDefinition(resultDefinition);
        DataType resultType = DataType.fromFriendlyName(resultDefinition.getDataType());
        IBasicType resultPrimitive = DataType.convertToPrimitive(result, resultType);

        if (LOG.isDebugEnabled()) {
            String returnValue = (resultPrimitive == null) ? null : resultPrimitive.getStringValue();
            LOG.debug("Result value was [{}] in [{}]", returnValue, serviceImplName);
        }

        if (resultType == DataType.DATASET
                && resultPrimitive instanceof BasicDataSet) {
            return ((BasicDataSet) resultPrimitive).getValue();
        }

        KVCollection results = new KVCollection();
        results.put(resultDefinition.getName(), resultPrimitive);
        itResult.addRow(results);

        return itResult;
    }

    /**
     * 给孪生体属性赋值
     *
     * @param serviceProvider
     * @param ruleTextObject
     * @throws Exception
     */
    private void setValue(IServiceProvider serviceProvider, RuleTextObject ruleTextObject, String value) {
        try {
            //测试数据
            /*String twinName = "demo_twin";
            propertyName = "flightPath";
            aspectPropName = "height";*/
            DigitalTwin digitalTwin = (DigitalTwin) serviceProvider;
            //TODO 通过孪生体名称、属性面、属性获取值
            DigitalTwin twin = DigitalTwinManager.getInstance().getEntity(digitalTwin.getCode());

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propertyName", new BasicString(ruleTextObject.getPropertyName()));
            kvCollection.put("aspectPropName", new BasicString(ruleTextObject.getAspectPropName()));
            kvCollection.put("value", new BasicString(value));
            DataSet dataSet = twin.executeService("SetPropertyValue", kvCollection);
            //{"dataSchema":{"description":"","fields":[{"dataType":"STRING","description":"AspectModel show name","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"showName","order":0,"sourceName":"AspectModel","sourceType":"AspectModel"},{"dataType":"DOUBLE","description":"latitude","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"latitude","order":0,"sourceName":"FlightPathAspectModel","sourceType":"AspectModel"},{"dataType":"STRING","description":"AspectModel name","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"name","order":0,"sourceName":"AspectModel","sourceType":"AspectModel"},{"dataType":"STRING","description":"flightId","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"flightId","order":0,"sourceName":"FlightPathAspectModel","sourceType":"AspectModel"},{"dataType":"STRING","description":"AspectModel description","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"description","order":0,"sourceName":"AspectModel","sourceType":"AspectModel"},{"dataType":"DOUBLE","description":"longitude","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"longitude","order":0,"sourceName":"FlightPathAspectModel","sourceType":"AspectModel"},{"dataType":"DOUBLE","description":"height","extraInfos":{},"isEntityKey":false,"isLocalOnly":false,"isLogged":false,"isPersistent":false,"isPrivate":false,"isReadOnly":false,"name":"height","order":0,"sourceName":"FlightPathAspectModel","sourceType":"AspectModel"}],"lastModifiedTimestamp":0,"modelType":"DataSchema","name":""},"empty":false,"fieldCount":7,"firstRow":{"latitude":{"serializedValue":3.0,"value":3.0},"flightId":{"serializedValue":"d","value":"d"},"longitude":{"serializedValue":3.0,"value":3.0},"height":{"serializedValue":3.0,"value":3.0}},"lastRow":{"$ref":"$.firstRow"},"length":1,"rowCount":1,"rows":[{"$ref":"$.firstRow"}]}
            LOG.info("调用twin.executeService的SetPropertyValue给孪生体【{}】-【{}】-【{}】赋值,入参kvCollection={},结果={}", ruleTextObject.getTwinName(),
                    ruleTextObject.getPropertyName(), ruleTextObject.getAspectPropName(), JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
        } catch (Exception e) {
            LOG.error("setValue异常,e={}", e);
        }
    }

    /**
     * 生成动态参数
     *
     * @param session
     * @param ruleObject
     */
    private void generateDynamicParam(KieSession session, RuleObject ruleObject) {

        Collection<KiePackage> packages = session.getKieBase().getKiePackages();
        KiePackage kiePackage = packages.stream().filter(p -> !p.getRules().isEmpty()).findFirst().orElse(null);

        if (kiePackage == null) {
            return;
        }

        Collection<FactType> factTypes = kiePackage.getFactTypes();
        for (FactType factType : factTypes) {
            Object value = JSON.parseObject(JSON.toJSONString(ruleObject.paramMap), factType.getFactClass());
            session.insert(value);
        }
    }

}