package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
            @ApiImplicitParam(paramType = "query", name = "userId", value = "用户id", dataType = "String", required = true)
    })
    @GetMapping(value = "/getLLMChatList")
    public Response<List<LLMChat>> getLLMChatList(String userId) {
        List<LLMChat> llmChatList = llmChatService.getLLMChatList(userId);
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
}
