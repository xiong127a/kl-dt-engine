package com.zb.kl.ignite;

import cn.hutool.core.convert.Convert;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.TestApplication;
import com.zb.kl.kldtskeleton.skeleton.AspectModel;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.io.Serializable;
import java.util.Map;
import java.util.Set;

/**
 * @date 2024/7/30 16:17
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class IgniteCacheAbleTest extends TestApplication {
    private static final String key = "andy";

    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Test
    public void testString(){
        igniteCacheAble.addValue(key,"hope");

        String stringResult = igniteCacheAble.getString(key);
        log.info("String result [{}]", stringResult);

        boolean containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);

        igniteCacheAble.delKey(key);

        containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    @Test
    public void testSet(){
        igniteCacheAble.addSetValue(key,"hope set1");
        igniteCacheAble.addSetValue(key,"hope set2");

        Set<String> setResult = igniteCacheAble.getSet(key);
        log.info("Set result [{}]", setResult);

        boolean containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);

        igniteCacheAble.delKey(key);

        containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    interface Student extends Serializable {
        void apply();
    }

    @Data
    static class StudentImpl implements Student{
        String id;
        @Override
        public void apply() {
            System.out.println("It's ok.");
        }
    }

    @Test
    public void testHashMap() throws JsonProcessingException {
        AspectModel aspectModel = new AspectModel();
        String s = new ObjectMapper().writeValueAsString(aspectModel);

        String s1 = new ObjectMapper().writeValueAsString(new StudentImpl());

        igniteCacheAble.addHashValue(key,"hope map1","hope value1");
        igniteCacheAble.addHashValue(key,"hope map2","hope value2");

        Map<String, String> hashEntriesResult = igniteCacheAble.getHashEntries(key);
        log.info("Hash result [{}]", hashEntriesResult);

        String hashValue = igniteCacheAble.getHashValue(key, "hope map1");
        log.info("Hash value result [{}]", hashValue);

        boolean containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);

        boolean containHashKeyResult = igniteCacheAble.hasHashKey(key, "hope map1");
        log.info("Contain hash key result [{}]",containHashKeyResult);

        igniteCacheAble.hashDel(key,"hope map1");
        containHashKeyResult = igniteCacheAble.hasHashKey(key, "hope map1");
        log.info("Contain hash key result [{}]",containHashKeyResult);

        igniteCacheAble.delKey(key);

        containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);
    }

    @Test
    public void object() throws JsonProcessingException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("key","value");
        jsonObject.put("key2","value2");

        igniteCacheAble.addValue(key,jsonObject.toJSONString());

        Object objValue = igniteCacheAble.getObjValue(key);
        Map<String, Object> map = new ObjectMapper().readValue(Convert.toStr(objValue), new TypeReference<>() {
        });

        log.info("String result [{}]", map);

        boolean containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);

        igniteCacheAble.delKey(key);

        containResult = igniteCacheAble.containKey(key);
        log.info("Contain result [{}]",containResult);
    }
}
