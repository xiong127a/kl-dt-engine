package com.zb.kl.busi.service;

import com.zb.kl.kldtcommons.entity.LLMChat;

import java.util.List;

public interface LLMChatService {
    List<LLMChat> getLLMChatList(String userId);
    Boolean deleteLLMChat(String id);

    Boolean updateLLMChat(LLMChat llmChat);
}
