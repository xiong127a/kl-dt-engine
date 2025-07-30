package com.zb.kl;

import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.utils.response.Response;

import java.util.List;
import java.util.Map;

/**
 * @Author: wyt
 * @CreateTime: 2025-07-18  16:55
 * @Description: TODO
 */
public class TestMainWyt {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    public static void main(String[] args) throws JsonProcessingException {
        String json = """
                {
                	"code": 100000,
                	"data": {
                		"schema": [
                			{
                				"code": "result",
                				"dataType": "STRING",
                				"description": "",
                				"name": "result",
                				"ordinal": 0
                			}
                		],
                		"data": [
                			{
                				"result": "{\\"filters\\":[{\\"fieldName\\":\\"PROP_dateTimeTest#Attr_dateTimeStr\\",\\"type\\":\\"GE\\",\\"value\\":\\"2025-05-13 11:16:07\\"},{\\"fieldName\\":\\"PROP_dateTimeTest#Attr_dateTimeStr\\",\\"type\\":\\"LE\\",\\"value\\":\\"2025-05-14 19:16:07\\"},{\\"fieldName\\":\\"PROP_dateTimeTest#Attr_guoji\\",\\"type\\":\\"EQ\\",\\"value\\":\\"中国\\"}],\\"type\\":\\"AND\\"}"
                			}
                		]
                	},
                	"message": "请求成功"
                }
                """;
        Object result = objectMapper.readValue(json, new TypeReference<>() {});
//      result = JSONUtil.parseObj(result).getByPath("data.data[0].result");
        result = JSONUtil.parseObj(result).getByPath("data.data[0].result");
        System.out.println("result = "+result);
    }
}
