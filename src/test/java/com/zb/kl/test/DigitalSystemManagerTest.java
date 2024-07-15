package com.zb.kl.test;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.KlDtEngineApplication;
import com.zb.kl.kldtmetadata.metadata.DigitalSystemDefinition;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.mapper.BuildAspect;
import com.zb.kl.mapper.BuildAspectMapper;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @date 2024/2/20 16:32
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RunWith(SpringRunner.class)
@SpringBootTest(classes = KlDtEngineApplication.class)
public class DigitalSystemManagerTest {
    private final BaseManager<DigitalSystem, DigitalSystemDefinition> digitalSystemManager = DigitalSystemManager.getInstance();

    private final String digitalSystemJson = "{\"digitalSystemData\":{\"digitalSystemCode\":\"test\",\"digitalSystemPath\":\"com.zb.kl.kldtcommons.digital_system.demo.digital_system.TestDigitalSystem\",\"digitalSystemConnectionPath\":\"com.zb.kl.kldtcommons.digital_system.demo.digital_system.TestDigitalSystemConnParam\"},\"digitalSystemConnParam\":{\"id\":\"1\",\"name\":\"noah\",\"host\":\"127.0.0.1\",\"port\":\"8080\"}}";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Resource
    private BuildAspectMapper buildAspectMapper;

    @Test
    public void testUpdateAspectDB() throws JsonProcessingException {
        List<BuildAspect> buildAspects = buildAspectMapper.selectList(Wrappers.emptyWrapper());

        for (BuildAspect aspect : buildAspects) {


            Map map = objectMapper.readValue(aspect.getData(), Map.class);
            Object name = map.get("name");

            if (null != name) {
                map.put("code", name);
                aspect.setCode(Convert.toStr(name));
            }
            map.remove("showName");

            Object properties = map.get("properties");
            if (null != properties) {
                List<Map> props = objectMapper.convertValue(properties, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");
                    }
                }

                map.put("properties", props);
            }

            Object subscriptions = map.get("subscriptions");
            if (null != subscriptions) {
                List<Map> props = objectMapper.convertValue(subscriptions, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");
                    }

                    if (prop.containsKey("extraInfos")) {
                        Map extraInfos = (Map) prop.get("extraInfos");

                        if (extraInfos.containsKey("code")) {
                            extraInfos.put("source", extraInfos.get("code"));
                            extraInfos.remove("code");
                        }
                    }
                }

                map.put("subscriptions", props);
            }

            Object services = map.get("services");
            if (null != services) {
                List<Map> servicesMap = objectMapper.convertValue(services, List.class);

                for (Map service : servicesMap) {
                    Object serviceName = service.get("name");
                    if (null != serviceName) {
                        service.put("code", serviceName);
                        service.remove("showName");
                    }

                    Object parameters = service.get("parameters");
                    if (null != parameters) {
                        List<Map> parametersMap = objectMapper.convertValue(parameters, List.class);

                        if (null != parametersMap) {
                            for (Map parameter : parametersMap) {

                                Object parameterName = parameter.get("name");
                                if (null != parameterName) {
                                    parameter.put("code", parameterName);
                                    parameter.remove("showName");
                                }

                            }
                        }

                        service.put("parameters", parametersMap);
                    }

                    Object result = service.get("result");
                    if (null != result) {
                        Map resultMap = objectMapper.convertValue(result, Map.class);

                        if (null != resultMap) {

                            Object resultName = resultMap.get("name");
                            if (null != resultName) {
                                resultMap.put("code", resultName);
                                resultMap.remove("showName");

                                if (resultMap.containsKey("extraInfos")) {
                                    Map extraInfos = (Map) resultMap.get("extraInfos");

                                    if (extraInfos.containsKey("code")) {
                                        extraInfos.put("source", extraInfos.get("code"));
                                        extraInfos.remove("code");
                                    }
                                }
                            }
                        }

                        service.put("result", resultMap);
                    }
                }

                map.put("services", servicesMap);
            }

            Object serviceImplementations = map.get("serviceImplementations");
            if (null != serviceImplementations) {
                List<Map> props = objectMapper.convertValue(serviceImplementations, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");

                        if (prop.containsKey("extraInfos")) {
                            Map extraInfos = (Map) prop.get("extraInfos");

                            if (extraInfos.containsKey("code")) {
                                extraInfos.put("source", extraInfos.get("code"));
                                extraInfos.remove("code");
                            }
                        }
                    }
                }

                map.put("serviceImplementations", props);
            }

            aspect.setData(objectMapper.writeValueAsString(map));
            buildAspectMapper.updateById(aspect);
        }

        System.out.println(buildAspects);
    }

    @Test
    public void testUpdateTwinDB() throws JsonProcessingException {
        List<BuildAspect> buildAspects = buildAspectMapper.selectList(Wrappers.emptyWrapper());

        for (BuildAspect aspect : buildAspects) {


            Map map = objectMapper.readValue(aspect.getData(), Map.class);
            Object name = map.get("name");

            if (null != name) {
                map.put("code", name);
                aspect.setCode(Convert.toStr(name));
            }
            map.remove("showName");

            Object properties = map.get("properties");
            if (null != properties) {
                List<Map> props = objectMapper.convertValue(properties, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");
                    }
                }

                map.put("properties", props);
            }

            Object propertyBindings = map.get("propertyBindings");
            if (null != propertyBindings) {
                List<Map> props = objectMapper.convertValue(propertyBindings, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");
                    }
                }

                map.put("propertyBindings", props);
            }

            Object services = map.get("services");
            if (null != services) {
                List<Map> servicesMap = objectMapper.convertValue(services, List.class);

                for (Map service : servicesMap) {
                    Object serviceName = service.get("name");
                    if (null != serviceName) {
                        service.put("code", serviceName);
                        service.remove("showName");
                    }

                    Object parameters = service.get("parameters");
                    if (null != parameters) {
                        List<Map> parametersMap = objectMapper.convertValue(parameters, List.class);

                        if (null != parametersMap) {
                            for (Map parameter : parametersMap) {

                                Object parameterName = parameter.get("name");
                                if (null != parameterName) {
                                    parameter.put("code", parameterName);
                                    parameter.remove("showName");
                                }

                            }
                        }

                        service.put("parameters", parametersMap);
                    }

                    Object result = service.get("result");
                    if (null != result) {
                        Map resultMap = objectMapper.convertValue(result, Map.class);

                        if (null != resultMap) {

                            Object resultName = resultMap.get("name");
                            if (null != resultName) {
                                resultMap.put("code", resultName);
                                resultMap.remove("showName");

                                if (resultMap.containsKey("extraInfos")) {
                                    Map extraInfos = (Map) resultMap.get("extraInfos");

                                    if (extraInfos.containsKey("code")) {
                                        extraInfos.put("source", extraInfos.get("code"));
                                        extraInfos.remove("code");
                                    }
                                }
                            }
                        }

                        service.put("result", resultMap);
                    }
                }

                map.put("services", servicesMap);
            }

            Object serviceImplementations = map.get("serviceImplementations");
            if (null != serviceImplementations) {
                List<Map> props = objectMapper.convertValue(serviceImplementations, List.class);

                for (Map prop : props) {
                    Object propName = prop.get("name");
                    if (null != propName) {
                        prop.put("code", propName);
                        prop.remove("showName");

                        if (prop.containsKey("extraInfos")) {
                            Map extraInfos = (Map) prop.get("extraInfos");

                            if (extraInfos.containsKey("code")) {
                                extraInfos.put("source", extraInfos.get("code"));
                                extraInfos.remove("code");
                            }
                        }
                    }
                }

                map.put("serviceImplementations", props);
            }

            aspect.setData(objectMapper.writeValueAsString(map));
            buildAspectMapper.updateById(aspect);
        }

        System.out.println(buildAspects);
    }

    @Test
    public void testFromDoc() throws Exception {
        DigitalSystem digitalSystem = digitalSystem();

        Assert.assertNotNull("digitalSystem cannot be null", digitalSystem);

        System.out.println(digitalSystem);
    }

    private DigitalSystem digitalSystem() throws Exception {
        DigitalSystemDefinition digitalSystemDefinition = objectMapper.readValue(digitalSystemJson, DigitalSystemDefinition.class);

        return digitalSystemManager.fromDocument(digitalSystemDefinition);
    }

    @Test
    public void testCreate() throws Exception {
        Assert.assertNotNull("digitalSystemManager cannot be null", digitalSystemManager);

        digitalSystemManager.createEntity(digitalSystem());
    }

    @Test
    public void testHave() throws Exception {
        Assert.assertNotNull("digitalSystemManager cannot be null", digitalSystemManager);

        digitalSystemManager.createEntity(digitalSystem());

        System.out.println(digitalSystemManager.hasEntity(digitalSystem()));
    }

    @Test
    public void testUpdate() throws Exception {
        Assert.assertNotNull("digitalSystemManager cannot be null", digitalSystemManager);

        digitalSystemManager.createEntity(digitalSystem());

        DigitalSystem digitalSystem = digitalSystem();

        Assert.assertNotNull("digitalSystem cannot be null", digitalSystem);

        digitalSystem.setDescription("update digitalSystem description");

        digitalSystemManager.updateEntity(digitalSystem);
    }

    @Test
    public void testDelete() throws Exception {
        Assert.assertNotNull("digitalSystemManager cannot be null", digitalSystemManager);

        digitalSystemManager.createEntity(digitalSystem());

        digitalSystemManager.deleteEntity(digitalSystem());
    }
}
