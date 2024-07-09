package com.zb.kl.test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.KlDtEngineApplication;
import com.zb.kl.kldtmetadata.metadata.DigitalSystemDefinition;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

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
