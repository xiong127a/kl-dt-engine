package com.zb.kl.persistence;

import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

/**
 * @date 2024/8/23 16:26
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class OpenTSDBExample {
    private static String putUrl = "http://192.168.6.86:4242/api/put";
    private static String queryUrl = "http://192.168.6.86:4242/api/query";
    private static String putBody = "{\"metric\":\"sys.cpu.nice\",\"timestamp\":1346846405,\"value\":\"197A\",\"tags\":{\"host\":\"web01\",\"dc\":\"lga\"}}";
    private static String queryBody = "{\"start\":1346846400,\"end\":1346848401,\"queries\":[{\"metric\":\"sys.cpu.nice\",\"tags\":{\"host\":\"web01\",\"dc\":\"lga\"}}]}";

    private static ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) throws JsonProcessingException {
        String postResult = HttpUtil.post(queryUrl, queryBody);

        List<Map<String, Object>> postResultMap = objectMapper.readValue(postResult, new TypeReference<>() {
        });

        HttpUtil.post(putUrl, putBody);
    }
}
