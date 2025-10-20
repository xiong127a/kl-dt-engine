package com.zb.kl.busi.service;

import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtskeleton.mapper.LLMKnowledgeTraceabilityMapper;
import com.zb.kl.model.LLMConfigurationVo;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

public interface LLMChatService {
    PageInfo<LLMChat> getLLMChatList(String userId, String entityCode, Long pageNo, Long pageSize);
    Boolean deleteLLMChat(String id);

    Boolean updateLLMChat(LLMChat llmChat);

    List<List<Map<String,Object>>> getLlmChatHistory(String sessionId);

    Boolean updateLLMConfiguration(LLMConfigurationVo vo);

    JSONArray knowledgeTraceability(String taskId);
}
