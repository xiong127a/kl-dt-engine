package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityConfig;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtcommons.entity.LLMKnowledgeTraceability;
import com.zb.kl.kldtcommons.utils.SnowflakeIdWorker;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityConfigMapper;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.mapper.LLMChatMapper;
import com.zb.kl.kldtskeleton.mapper.LLMKnowledgeTraceabilityMapper;
import com.zb.kl.model.LLMConfigurationVo;
import com.zb.kl.persistence.OpenTSDB;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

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
    private LLMKnowledgeTraceabilityMapper traceabilityMapper;

    @Resource
    private OpenTSDB openTSDB;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 雪花算法
    private final SnowflakeIdWorker idWorker = new SnowflakeIdWorker(1, 4);

    @Override
    public PageInfo<LLMChat> getLLMChatList(String userId, String entityCode, Long pageNo, Long pageSize) {
        List<LLMChat> list = llmChatMapper.getLLMChatList(userId, entityCode, (pageNo - 1) * pageSize, pageSize);
        if (list == null || list.isEmpty()) {
            return null;
        }
        Long count = llmChatMapper.countPageByUserId(userId, entityCode);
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


        dps.entrySet().stream().sorted(Comparator.comparingInt(entry -> Integer.parseInt(entry.getKey()))).forEach(entry -> {
            JSONObject jsonObject = JSON.parseObject(entry.getValue().toString());

            // 防御性空值处理
            String taskId = jsonObject.getString("taskId");
            JSONArray messages = jsonObject.getJSONArray("messages");

            List<Map<String, Object>> oneRound = new ArrayList<>();
            for (Object message : messages) {
                Map<String, Object> map = JSON.parseObject(message.toString(), new TypeReference<Map<String, Object>>() {
                });
                if(StrUtil.isNotEmpty(taskId)){
                    map.put("taskId", taskId);
                }
                oneRound.add(map);
            }
            result.add(oneRound);
        });

        return result;
    }

    @Override
    public Boolean updateLLMConfiguration(LLMConfigurationVo vo) {
        DigitalTwinEntityConfig llmConfiguration = entityConfigMapper.getByEntityId(vo.getEntityId());
        DigitalTwinEntity entity = digitalTwinEntityMapper.selectById(vo.getEntityId());
        DateTime dateTime = DateUtil.date();
        if (llmConfiguration == null) {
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
        if (StrUtil.isEmpty(settingInfo)) {
            dataSet = JSON.parseObject(getDataSet());
        } else {
            dataSet = JSON.parseObject(settingInfo);
        }
        JSONObject data0;
        JSONArray data = dataSet.getJSONArray("data");
        if (data == null) {
            data = new JSONArray();
            data0 = new JSONObject();
            data.add(data0);
        }
        data0 = data.getJSONObject(0);
        setDataSet(data0, vo);
        llmConfiguration.setConfigInfo(dataSet.toJSONString());
        return entityConfigMapper.updateById(llmConfiguration) > 0;
    }

    @Override
    public org.json.JSONArray knowledgeTraceability(String taskId) {
        LambdaQueryWrapper<LLMKnowledgeTraceability> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(LLMKnowledgeTraceability::getTaskId, taskId);
        List<LLMKnowledgeTraceability> traceabilityList = traceabilityMapper.selectList(queryWrapper);
        if(CollUtil.isEmpty(traceabilityList)){
            return new org.json.JSONArray();
        }
        org.json.JSONArray data = new org.json.JSONArray();
        traceabilityList.forEach(traceability -> {
            if(StrUtil.isNotEmpty(traceability.getTraceability())){
                JSONObject jsonObject = JSON.parseObject(traceability.getTraceability());
                data.put(jsonObject);
            }
        });
        return data;
    }

    public void setDataSet(JSONObject data0, LLMConfigurationVo vo) {
        if (StrUtil.isNotEmpty(vo.getSystemPrompt())) {
            data0.put("systemPrompt", vo.getSystemPrompt());
        }
        if (StrUtil.isNotEmpty(vo.getNextStepPrompt())) {
            data0.put("nextStepPrompt", vo.getNextStepPrompt());
        }
        if (StrUtil.isNotEmpty(vo.getVllmDatasource())) {
            data0.put("vllmDatasource", vo.getVllmDatasource());
        }
        if (StrUtil.isNotEmpty(vo.getToolCodeArray())) {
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
