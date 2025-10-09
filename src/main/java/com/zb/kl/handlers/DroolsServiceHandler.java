package com.zb.kl.handlers;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtcommons.entity.dto.RuleObject;
import com.zb.kl.kldtcommons.entity.dto.RuleResult;
import com.zb.kl.kldtcommons.rule.RuleTextObject;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.*;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.DataSetInstanceFactory;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.handlers.adapters.DtDataSetAdapter;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import org.apache.commons.lang3.StringUtils;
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
import org.springframework.web.util.HtmlUtils;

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
         * drools内容，从extraInfos中的source中取
         * 规则用到的变量,从drools_rule_text_obj中取
         *
         * "serviceImplementations": [{
         * 	"code": "testRule3",
         * 	"createTime": "2025-09-28T16:30:46",
         * 	"description": "",
         * 	"extraInfos": {
         * 		"drools_rule_text_obj": "{\"dT_xuexiao_description\":{\"aspectPropCode\":\"\",\"aspectPropName\":\"\",\"id\":1972543110168944640,\"itemRange\":\"then\",\"objectType\":\"String\",\"propertyCode\":\"description\",\"propertyName\":\"描述\",\"serviceId\":\"057cbb6c91a2409d857d71fda00454d9\",\"twinCode\":\"DT_xuexiao\",\"twinName\":\"学校_规则测试\"},\"dT_xuexiao_PROP_lianxifangshi_Attr_phone\":{\"aspectPropCode\":\"Attr_phone\",\"aspectPropName\":\"手机\",\"id\":1972543110168944641,\"itemRange\":\"when\",\"objectType\":\"String\",\"propertyCode\":\"PROP_lianxifangshi\",\"propertyName\":\"联系方式\",\"serviceId\":\"057cbb6c91a2409d857d71fda00454d9\",\"twinCode\":\"DT_xuexiao\",\"twinName\":\"学校_规则测试\"},\"dT_xuexiao_code\":{\"aspectPropCode\":\"\",\"aspectPropName\":\"\",\"id\":1972543110168944642,\"itemRange\":\"when\",\"objectType\":\"String\",\"propertyCode\":\"code\",\"propertyName\":\"编码\",\"serviceId\":\"057cbb6c91a2409d857d71fda00454d9\",\"twinCode\":\"DT_xuexiao\",\"twinName\":\"学校_规则测试\"}}",
         * 		"source": "package rules\n\nimport java.util.Map\nimport java.util.Date\nimport org.slf4j.Logger\nimport org.slf4j.LoggerFactory\nimport com.zb.kl.kldtcommons.entity.dto.RuleObject\nimport com.zb.kl.kldtcommons.entity.dto.RuleResult\nimport com.zb.kl.kldtcommons.utils.DroolsUtil\n\ndeclare Param\n    dT_xuexiao_description: String \ndT_xuexiao_PROP_lianxifangshi_Attr_phone: String \ndT_xuexiao_code: String \n\nend\n\nrule rule_name\n    when\n        p: Map()\n        obj: RuleObject()\n        param: Param(obj.params(\"dT_xuexiao_PROP_lianxifangshi_Attr_phone\")  ==  18330034255 &&  obj.params(\"dT_xuexiao_code\")  ==  123 )\n        log: Logger()\n        r: RuleResult()\n    then\n        p.clear();\n        p.put(\"DT_xuexiao_description\",\"通过\");\n        r.setData(p);\nend"
         * 	},
         * 	"name": "testRule3",
         * 	"processType": "drools",
         * 	"updateTime": "2025-09-29T14:04:54"
         * }]
         */
        LOG.info("规则服务名称={}", getServiceImpl().getName());
        String serviceId = getServiceImpl().getId();
        this.droolsContent = (String) getServiceImpl().getExtraInfos().get("source");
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

        this.serviceImplName = getServiceImpl().getCode();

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
            //服务code
            String serviceCode = serviceDefinition.getCode();
            //孪生体
            DigitalTwin digitalTwin = (DigitalTwin) serviceProvider;

            /* execute drools*/
            //获取组装规则执行所需入参
            Map<String, Object> paramMap = new HashMap<>();
            if (CollUtil.isNotEmpty(allTextObjectList)) {
                for (RuleTextObject ruleTextObject : allTextObjectList) {
//                    String abilityCode = digitalTwin.getAbilityCode();
                    /*String relationCode = ruleTextObject.getRelationCode();
                    String twinName = ruleTextObject.getTwinName();
                    String propertyName = ruleTextObject.getPropertyName();
                    String aspectPropName = ruleTextObject.getAspectPropName();
                    //规则的key：【孪生体名称】_【属性面】_【属性】
                    String nodeCode = relationCode + "_" + twinName + "_" + propertyName + "_" + aspectPropName;*/

                    String twinCode = ruleTextObject.getTwinCode();
                    String propertyCode = ruleTextObject.getPropertyCode();
                    String aspectPropCode = ruleTextObject.getAspectPropCode();
                    //关联code,关联孪生体取值时用
                    String relationCode = ruleTextObject.getRelationCode();

                    KVCollection kvCollection = new KVCollection();
                    kvCollection.setStringValue("propertyName", new BasicString(propertyCode));

                    //规则的key：【孪生体code】_【属性面code】_【属性code】
                    String nodeCode = twinCode + "_" + propertyCode;
                    if (StrUtil.isNotEmpty(aspectPropCode)) {
                        nodeCode += "_" + aspectPropCode;
                        kvCollection.put("aspectPropertyNames", new BasicString(aspectPropCode));
                    }

                    //查询孪生体的属性值出参
                    DataSet dataSet = null;
                    try {
                        if(StrUtil.isEmpty(relationCode)){
                            //当前孪生体取值
                            try {
                                if (StrUtil.isEmpty(aspectPropCode)){
                                    IBasicType value = digitalTwin.getPropertyValue(propertyCode);
                                    LOG.info("调用twin.executeService的getPropertyValues从孪生体【{}】取值,结果={}", propertyCode, value.getValue());
                                    //组装规则执行入参,变量名首字母小写
                                    paramMap.put(StringUtils.uncapitalize(nodeCode), value.getValue());
                                }else{
                                    dataSet = (DataSet) serviceProvider.executeService("getAspectValues", kvCollection);
                                    //出参结构：{"schema":[{"dataType":"DOUBLE","name":"height","description":"height","order":0}],"data":[{"height":8848}]}
                                    LOG.info("调用twin.executeService的getAspectValues从孪生体【{}】-【{}】-【{}】取值,入参kvCollection={},结果={}",
                                            twinCode, propertyCode, aspectPropCode, JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
                                }
                            } catch (Exception e) {
                                LOG.info("孪生体【{}】的属性面【{}】的属性【{}】没有值", twinCode, propertyCode, aspectPropCode);
                            }
                        }else{
                            //跨孪生体取值
                            try {
                                dataSet = digitalTwin.executeRelationTwinService(twinCode, "getAspectValues", kvCollection, relationCode);
                                //出参结构：{"schema":[{"dataType":"DOUBLE","name":"height","description":"height","order":0}],"data":[{"height":8848}]}
                                LOG.info("调用twin.executeService的getAspectValues从孪生体【{}】- 关联code=【{}】 -【{}】-【{}】取值,入参kvCollection={},结果={}",
                                        twinCode, relationCode, propertyCode, aspectPropCode, JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
                            } catch (Exception e) {
                                LOG.info("孪生体【{}】的关联code=【{}】的孪生体的属性面【{}】的属性【{}】没有值", twinCode, relationCode, propertyCode, aspectPropCode);
                            }
                        }

                        if (dataSet != null) {
                            JSONObject twinResultJsonObj = dataSet.toJSON();
                            if (twinResultJsonObj != null) {
                                //1.dataset结构
                                JSONArray datasetArr = twinResultJsonObj.getJSONArray("data");
                                JSONObject obj = datasetArr.getJSONObject(0);
                                if (obj.has(aspectPropCode) && obj.get(aspectPropCode) != null) {
                                    //组装规则执行入参,变量名首字母小写
                                    paramMap.put(StringUtils.uncapitalize(nodeCode), obj.get(aspectPropCode));
                                }
                            }
                        }

                        //取服务定义的入参
                        if (null != params) {
                            List<FieldDefinition> fieldDefs = getServiceDefinition().getParameters();
                            for (FieldDefinition inputParam : fieldDefs) {
                                String paramCode = inputParam.getCode();
                                Object value = params.getValue(paramCode);
                                if (null != value) {
                                    //组装规则执行入参
                                    paramMap.put(paramCode, value);
                                }else{
                                    //取默认值
                                    IBasicType defaultValue = inputParam.getDefaultValue();
                                    if (null != defaultValue) {
                                        //组装规则执行入参
                                        paramMap.put(paramCode, defaultValue.getValue());
                                    }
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
            LOG.info("规则执行入参paramMap={}, droolsContent={}",  JSON.toJSONString(paramMap), droolsContent);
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
                LOG.info("规则入参不符合条件,未执行出结果,serviceCode={}", serviceCode);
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
                //如果是孪生体属性的话，需要动态赋值,key首字母转成小写再取
                if (thenTextObjectMap.containsKey(StringUtils.uncapitalize(key))) {
                    RuleTextObject ruleTextObject = thenTextObjectMap.get(StringUtils.uncapitalize(key));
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
            DigitalTwin twin = DigitalTwinManager.getInstance().getEntity(digitalTwin.getCode());

            String twinCode = ruleTextObject.getTwinCode();
            String relationCode = ruleTextObject.getRelationCode();
            String propertyCode = ruleTextObject.getPropertyCode();
            String aspectPropCode = ruleTextObject.getAspectPropCode();
            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propertyName", new BasicString(propertyCode));
            //面的属性赋值
            JSONObject aspectValues= new JSONObject();
            aspectValues.put(aspectPropCode, value);
            kvCollection.put("aspectPropValues", new BasicJSON(aspectValues));

            DataSet dataSet = null;
            if (StrUtil.isEmpty(relationCode)){
                //当前孪生体赋值
                try {
                    if (StrUtil.isEmpty(aspectPropCode)){
                        LOG.info("aspectPropCode为空,给孪生体【{}】的属性【{}】赋值,入参={}", twinCode, propertyCode, value);
                        twin.setPropertyValue(propertyCode, new BasicString(value));
                    }else{
                        dataSet = (DataSet) serviceProvider.executeService("setPropertyValues", kvCollection);
                        //出参结构：{"schema":[{"dataType":"DOUBLE","name":"height","description":"height","order":0}],"data":[{"height":8848}]}
                        LOG.info("调用twin.executeService的SetPropertyValue给孪生体【{}】-【{}】-【{}】赋值,入参kvCollection={},结果={}",
                                twinCode, propertyCode, aspectPropCode, JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
                    }
                } catch (Exception e) {
                    LOG.info("给孪生体【{}】的属性面【{}】的属性【{}】赋值异常:{}", twinCode, propertyCode, aspectPropCode, e);
                }
            }else{
                //跨孪生体赋值
                try {
                    dataSet = twin.executeRelationTwinService(twinCode, "SetPropertyValue", kvCollection, relationCode);
                    //出参结构：{"schema":[{"dataType":"DOUBLE","name":"height","description":"height","order":0}],"data":[{"height":8848}]}
                    LOG.info("调用twin.executeService的SetPropertyValue给孪生体【{}】- 关联code=【{}】 -【{}】-【{}】赋值,入参kvCollection={},结果={}",
                            twinCode, relationCode, propertyCode, aspectPropCode, JSON.toJSON(kvCollection), JSON.toJSON(dataSet));
                } catch (Exception e) {
                    LOG.info("给孪生体【{}】的关联code=【{}】的孪生体的属性面【{}】的属性【{}】赋值异常", twinCode, relationCode, propertyCode, aspectPropCode);
                }
            }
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