package com.zb.kl.test;

import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.KlDtEngineApplication;
import com.zb.kl.kldtskeleton.utils.IgniteCacheUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.Map;
import java.util.Set;

/**
 * @date 2024/7/30 16:17
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@SpringBootTest(classes = KlDtEngineApplication.class)
@RunWith(SpringRunner.class)
public class IgniteCacheUtilTest {
    private static final String key = "andy";

    @Test
    public void testString(){
        IgniteCacheUtil.addValue(key,"hope");

        String stringResult = IgniteCacheUtil.getString(key);
        log.info("String result [{}]", stringResult);

        boolean containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);

        IgniteCacheUtil.delKey(key);

        containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    @Test
    public void testSet(){
        IgniteCacheUtil.addSetValue(key,"hope set1");
        IgniteCacheUtil.addSetValue(key,"hope set2");

        Set<String> setResult = IgniteCacheUtil.getSet(key);
        log.info("Set result [{}]", setResult);

        boolean containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);

        IgniteCacheUtil.delKey(key);

        containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    @Test
    public void testHashMap(){
        IgniteCacheUtil.addHashValue(key,"hope map1","hope value1");
        IgniteCacheUtil.addHashValue(key,"hope map2","hope value2");

        Map<String, String> hashEntriesResult = IgniteCacheUtil.getHashEntries(key);
        log.info("Hash result [{}]", hashEntriesResult);

        String hashValue = IgniteCacheUtil.getHashValue(key, "hope map1");
        log.info("Hash value result [{}]", hashValue);

        boolean containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);

        boolean containHashKeyResult = IgniteCacheUtil.hasHashKey(key, "hope map1");
        log.info("Contain hash key result [{}]",containHashKeyResult);

        IgniteCacheUtil.hashDel(key,"hope map1");
        containHashKeyResult = IgniteCacheUtil.hasHashKey(key, "hope map1");
        log.info("Contain hash key result [{}]",containHashKeyResult);

        IgniteCacheUtil.delKey(key);

        containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    @Test
    public void object() throws JsonProcessingException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("key","value");
        jsonObject.put("key2","value2");

        IgniteCacheUtil.addValue(key,jsonObject.toJSONString());

        Object objValue = IgniteCacheUtil.getObjValue(key);
        Map<String, Object> map = new ObjectMapper().readValue(Convert.toStr(objValue), new TypeReference<>() {
        });

        log.info("String result [{}]", map);

        boolean containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);

        IgniteCacheUtil.delKey(key);

        containResult = IgniteCacheUtil.containKey(key);
        log.info("Contain result [{}]",containResult);
    }
}
