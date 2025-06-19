package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityConfig;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtcommons.utils.SnowflakeIdWorker;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityConfigMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.mapper.LLMChatMapper;
import com.zb.kl.model.LLMConfigurationVo;
import com.zb.kl.persistence.OpenTSDB;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * @Author: wyt
 * @CreateTime: 2025-03-18  19:16
 * @Description: TODO
 */
@Slf4j
@Service
public class LLMChatServiceImpl implements LLMChatService {
    @Resource
    private LLMChatMapper llmChatMapper;
    @Resource
    private DigitalTwinEntityConfigMapper entityConfigMapper;
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private OpenTSDB openTSDB;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 雪花算法
    private final SnowflakeIdWorker idWorker = new SnowflakeIdWorker(1, 4);

    @Override
    public PageInfo<LLMChat> getLLMChatList(String userId, Long pageNo, Long pageSize) {
        List<LLMChat> list = llmChatMapper.getLLMChatList(userId, (pageNo - 1) * pageSize, pageSize);
        if (list == null || list.isEmpty()) {
            return null;
        }
        Long count = llmChatMapper.countPageByUserId(userId);
        long totalPage = BigDecimal.valueOf(count).divide(BigDecimal.valueOf(pageSize), RoundingMode.UP).longValue();
        return PageInfo.page(list, count, totalPage, pageNo, pageSize);
    }

    @Override
    public Boolean deleteLLMChat(String id) {
        return llmChatMapper.deleteById(id) > 0;
    }

    @Override
    public Boolean updateLLMChat(LLMChat llmChat) {
        llmChat.setUpdateTime(new DateTime());
        return llmChatMapper.updateById(llmChat) > 0;
    }

    @Override
    public List<List<Map<String, Object>>> getLlmChatHistory(String sessionId) {
        List<List<Map<String, Object>>> result = new ArrayList<>();

        List<Map<String, Object>> llmChatHistory = openTSDB.getLlmChatHistory(sessionId);
        if (llmChatHistory == null || llmChatHistory.isEmpty()) {
            return result;
        }

        Map<String, Object> dps = (Map<String, Object>) llmChatHistory.get(0).get("dps");
        Map.Entry<String, Object> maxEntry = dps.entrySet().stream()
                .max(Comparator.comparingInt(entry -> Integer.parseInt(entry.getKey())))
                .orElse(null);

        Object maxValue = maxEntry != null ? maxEntry.getValue() : null;
        if (null == maxValue) {
            return result;
        }
        try {
            // 更清晰的变量命名
            List<Map<String, List<Map<String, Object>>>> parsedData = objectMapper.readValue(
                    maxValue.toString(),
                    new TypeReference<>() {
                    }
            );

            List<Map<String, Object>> filteredMessages = new ArrayList<>();
            for (Map<String, List<Map<String, Object>>> dataMap : parsedData) {
                // 防御性空值处理
                List<Map<String, Object>> messages = dataMap.getOrDefault("messages", Collections.emptyList());

                // 创建副本避免修改原始数据
                List<Map<String, Object>> messagesCopy = new ArrayList<>(messages);
                messagesCopy.removeIf(message ->
                        "user".equals(message.get("role")) &&
                                String.valueOf(message.get("content")).startsWith("您可以使用")
                );

                filteredMessages.addAll(messagesCopy);
            }

            List<Map<String, Object>> currentGroup = null;
            for (Map<String, Object> message : filteredMessages) {
                if ("user".equals(message.get("role"))) {
                    currentGroup = new ArrayList<>();
                    result.add(currentGroup);
                }

                if (currentGroup != null) {
                    currentGroup.add(message);
                }
            }
            return result;
        } catch (IOException e) {
            // 处理JSON解析异常
            throw new RuntimeException("Failed to parse input data", e);
        }

    }

    @Override
    public Boolean updateLLMConfiguration(LLMConfigurationVo vo) {
        DigitalTwinEntityConfig llmConfiguration = entityConfigMapper.getByEntityId(vo.getEntityId());
        DigitalTwinEntity entity = digitalTwinEntityMapper.selectById(vo.getEntityId());
        DateTime dateTime = DateUtil.date();
        if(llmConfiguration == null){
            JSONObject data0 = new JSONObject();
            setDataSet(data0, vo);
            JSONArray data = new JSONArray();
            data.add(data0);
            JSONObject dataSet = JSON.parseObject(getDataSet());
            dataSet.put("data", data);
            llmConfiguration = new DigitalTwinEntityConfig().setId(idWorker.nextId() + "").setEntityId(vo.getEntityId()).setEntityCode(entity.getEntityCode()).setConfigInfo(dataSet.toJSONString()).setCreateTime(dateTime).setUpdateTime(dateTime);
            return entityConfigMapper.insert(llmConfiguration) > 0;
        }
        JSONObject dataSet;
        String settingInfo = llmConfiguration.getConfigInfo();
        if(StrUtil.isEmpty(settingInfo)){
            dataSet = JSON.parseObject(getDataSet());
        }else{
            dataSet = JSON.parseObject(settingInfo);
        }
        JSONObject data0;
        JSONArray data = dataSet.getJSONArray("data");
        if(data == null){
            data = new JSONArray();
            data0 = new JSONObject();
            data.add(data0);
        }
        data0 = data.getJSONObject(0);
        setDataSet(data0, vo);
        llmConfiguration.setConfigInfo(dataSet.toJSONString());
        return entityConfigMapper.updateById(llmConfiguration) > 0;
    }

    public void setDataSet(JSONObject data0, LLMConfigurationVo vo) {
        if(StrUtil.isNotEmpty(vo.getSystemPrompt())){
            data0.put("systemPrompt", vo.getSystemPrompt());
        }
        if(StrUtil.isNotEmpty(vo.getNextStepPrompt())){
            data0.put("nextStepPrompt", vo.getNextStepPrompt());
        }
        if(StrUtil.isNotEmpty(vo.getVllmDatasource())){
            data0.put("vllmDatasource", vo.getVllmDatasource());
        }
        if(StrUtil.isNotEmpty(vo.getToolCodeArray())){
            JSONObject toolCodeArray = JSON.parseObject(vo.getToolCodeArray());
            data0.put("toolCodeArray", toolCodeArray.toJSONString());
        }
    }


    public String getDataSet() {
        return """
                {
                    "schema": [
                        {
                            "code": "systemPrompt",
                            "dataType": "STRING",
                            "name": "系统提示词",
                            "description": "系统提示词",
                            "ordinal": 0
                        },
                        {
                            "code": "nextStepPrompt",
                            "dataType": "STRING",
                            "name": "下一步提示词",
                            "description": "下一步提示词",
                            "ordinal": 1
                        },
                        {
                            "code": "vllmDatasource",
                            "dataType": "STRING",
                            "name": "VLLM数据源",
                            "description": "VLLM数据源",
                            "ordinal": 2
                        },
                        {
                            "code": "toolCodeArray",
                            "dataType": "JSON",
                            "name": "工具编码集合",
                            "description": "工具编码集合",
                            "ordinal": 3
                        }
                    ]
                }
                """;
    }
}
