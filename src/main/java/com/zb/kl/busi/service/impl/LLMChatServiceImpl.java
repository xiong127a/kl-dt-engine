package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DateTime;
import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtskeleton.mapper.LLMChatMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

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

    @Override
    public PageInfo<LLMChat> getLLMChatList(String userId, Long pageNo, Long pageSize) {
        List<LLMChat> list = llmChatMapper.getLLMChatList(userId, (pageNo - 1) * pageSize, pageSize);
        if(list == null || list.isEmpty()){
            return null;
        }
        Long count = llmChatMapper.countPageByUserId(userId);
        long totalPage = BigDecimal.valueOf(count).divide(BigDecimal.valueOf(pageSize), RoundingMode.UP) .longValue();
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
}
