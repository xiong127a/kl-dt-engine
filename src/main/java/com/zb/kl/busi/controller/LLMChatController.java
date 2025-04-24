package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.model.LLMConfigurationVo;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @Author: wyt
 * @CreateTime: 2025-03-19  10:17
 * @Description: TODO
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/LLMChat")
public class LLMChatController {
    private final LLMChatService llmChatService;

    @ApiOperation(value = "获取用户会话列表", notes = "获取用户会话列表")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "userId", value = "用户id", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "pageNo", value = "当前页数", dataType = "Long", required = true),
            @ApiImplicitParam(paramType = "query", name = "pageSize", value = "每页显示条数", dataType = "Long", required = true)
    })
    @GetMapping(value = "/getLLMChatList")
    public Response<PageInfo<LLMChat>> getLLMChatList(String userId, Long pageNo, Long pageSize) {
        PageInfo<LLMChat> llmChatList = llmChatService.getLLMChatList(userId, pageNo, pageSize);
        return Response.success(llmChatList);
    }

    @ApiOperation(value = "根据id删除会话", notes = "根据id删除会话")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "id", value = "会话id", dataType = "String", required = true)
    })
    @GetMapping(value = "/deleteLLMChat")
    public Response<Object> deleteLLMChat(String id) {
        Boolean deleteLLMChat = llmChatService.deleteLLMChat(id);
        return deleteLLMChat ? Response.success() : Response.failure();
    }

    @ApiOperation(value = "更新会话信息", notes = "更新会话信息")
    @PostMapping(value = "/updateLLMChat")
    public Response<Object> updateLLMChat(@RequestBody LLMChat llmChat) {
        Boolean updateLLMChat = llmChatService.updateLLMChat(llmChat);
        return updateLLMChat ? Response.success() : Response.failure();
    }

    @ApiOperation(value = "通过sessionid查询大模型会话历史数据", notes = "通过sessionid查询大模型会话历史数据")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "sessionId", value = "会话id", dataType = "String", required = true)
    })
    @GetMapping(value = "/getLlmChatHistory")
    public Response<List<List<Map<String,Object>>>> getLlmChatHistory(String sessionId) {
        log.info("通过sessionid查询大模型会话历史数据{}", sessionId);

        List<List<Map<String,Object>>> result = llmChatService.getLlmChatHistory(sessionId);
        log.info("通过sessionid查询大模型会话历史数据结果{}", result);

        return Response.success(result);
    }

    @ApiOperation(value = "更新LLM配置", notes = "更新LLM配置")
    @PostMapping(value = "/updateLLMConfiguration")
    public Response<Object> updateLLMConfiguration(@RequestBody LLMConfigurationVo vo){
        if(llmChatService.updateLLMConfiguration(vo)){
            return Response.success();
        }
        return Response.failure();
    }
}
