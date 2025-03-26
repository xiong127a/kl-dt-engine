package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DateTime;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtskeleton.mapper.LLMChatMapper;
import com.zb.kl.persistence.OpenTSDB;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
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
    private OpenTSDB openTSDB;
    private final ObjectMapper objectMapper = new ObjectMapper();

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

}
