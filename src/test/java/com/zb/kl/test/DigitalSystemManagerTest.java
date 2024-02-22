//package com.zb.kl.test;
//
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.zb.kl.KlDtCommonsApplication;
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.test.context.junit4.SpringRunner;
//
///**
// * @date 2024/2/20 16:32
// * @author chenghuikang
// * @version 1.0
// * @description
// **/
//
//@RunWith(SpringRunner.class)
//@SpringBootTest(classes = KlDtCommonsApplication.class)
//public class DigitalSystemManagerTest {
//    private final DigitalSystemManager digitalSystemManager = DigitalSystemManager.getDigitalSystemManager();
//
//    private String digitalSystemJson = "{\"digitalSystemPath\":{\"digitalSystemCode\":\"test\",\"digitalSystemPath\":\"com.zb.kl.kldtcommons.digital_system.demo.digital_system.TestDigitalSystem\",\"digitalSystemConnectionPath\":\"com.zb.kl.kldtcommons.digital_system.demo.digital_system.TestDigitalSystemConnParam\"},\"connectionParam\":{\"id\":\"1\",\"name\":\"noah\",\"host\":\"127.0.0.1\",\"port\":\"8080\"}}";
//
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    @Test
//    public void testFromDoc() throws JsonProcessingException {
//        digitalSystem();
//    }
//
//    private DigitalSystem digitalSystem() throws JsonProcessingException {
//        DigitalSystemDefinition digitalSystemDefinition = objectMapper.readValue(digitalSystemJson, DigitalSystemDefinition.class);
//
//        return digitalSystemManager.fromDocument(digitalSystemDefinition);
//    }
//
//    @Test
//    public void testCreate() throws Exception {
//        digitalSystemManager.createEntity(digitalSystem());
//    }
//
//    @Test
//    public void testHave() throws JsonProcessingException {
//        digitalSystemManager.hasEntity(digitalSystem());
//    }
//
//    @Test
//    public void testUpdate() throws Exception {
//        DigitalSystem digitalSystem = digitalSystem();
//
//        digitalSystem.setDigitalSystemCode("update code");
//
//        digitalSystemManager.updateEntity(digitalSystem);
//    }
//
//    @Test
//    public void testDelete() throws Exception {
//        digitalSystemManager.deleteEntity(digitalSystem());
//    }
//}
