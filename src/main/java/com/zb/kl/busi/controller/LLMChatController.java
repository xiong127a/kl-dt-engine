package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.LLMChatService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.LLMChat;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.model.LLMConfigurationVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "LLMChat", description = "LLMChat")
@RestController
@RequiredArgsConstructor
@RequestMapping("/LLMChat")
public class LLMChatController {
    private final LLMChatService llmChatService;

    @Operation(summary = "获取用户会话列表",
            description = "获取用户会话列表",
            parameters = {
                    @Parameter(name = "userId", description = "用户id", required = true, example = ""),
                    @Parameter(name = "entityCode", description = "实体code", required = true, example = ""),
                    @Parameter(name = "pageNo", description = "当前页数", required = true, example = ""),
                    @Parameter(name = "pageSize", description = "每页显示条数", required = true, example = "")
            })
    @GetMapping(value = "/getLLMChatList")
    public Response<PageInfo<LLMChat>> getLLMChatList(String userId, String entityCode, Long pageNo, Long pageSize) {
        PageInfo<LLMChat> llmChatList = llmChatService.getLLMChatList(userId, entityCode, pageNo, pageSize);
        return Response.success(llmChatList);
    }

    @Operation(summary = "根据id删除会话", description = "根据id删除会话",
            parameters = {
                    @Parameter(name = "id", description = "会话id", required = true, example = "")
            })
    @GetMapping(value = "/deleteLLMChat")
    public Response<Object> deleteLLMChat(String id) {
        Boolean deleteLLMChat = llmChatService.deleteLLMChat(id);
        return deleteLLMChat ? Response.success() : Response.failure();
    }

    @Operation(summary = "更新会话信息", description = "更新会话信息")
    @PostMapping(value = "/updateLLMChat")
    public Response<Object> updateLLMChat(@RequestBody LLMChat llmChat) {
        Boolean updateLLMChat = llmChatService.updateLLMChat(llmChat);
        return updateLLMChat ? Response.success() : Response.failure();
    }

    @Operation(summary = "通过sessionid查询大模型会话历史数据", description = "通过sessionid查询大模型会话历史数据",
            parameters = {
                    @Parameter(name = "sessionId", description = "会话id", required = true, example = "")
            })
    @GetMapping(value = "/getLlmChatHistory")
    public Response<List<List<Map<String,Object>>>> getLlmChatHistory(String sessionId) {
        log.info("通过sessionid查询大模型会话历史数据{}", sessionId);

        List<List<Map<String,Object>>> result = llmChatService.getLlmChatHistory(sessionId);
        log.info("通过sessionid查询大模型会话历史数据结果{}", result);

        return Response.success(result);
    }

    @Operation(summary = "更新LLM配置", description = "更新LLM配置")
    @PostMapping(value = "/updateLLMConfiguration")
    public Response<Object> updateLLMConfiguration(@RequestBody LLMConfigurationVo vo){
        if(llmChatService.updateLLMConfiguration(vo)){
            return Response.success();
        }
        return Response.failure();
    }

    @Operation(summary = "溯源列表", description = "通过taskId查询溯源列表",
            parameters = {
                    @Parameter(name = "taskId", description = "任务id", required = true, example = "")
            })
    @GetMapping(value = "/knowledgeTraceability")
    public Response<Object> knowledgeTraceability(String taskId) {
        log.info("溯源列表接口参数 {}", taskId);

        org.json.JSONArray result = llmChatService.knowledgeTraceability(taskId);
        log.info("溯源列表接口参数 结果{}", result);

        return Response.success(result);
    }
}
