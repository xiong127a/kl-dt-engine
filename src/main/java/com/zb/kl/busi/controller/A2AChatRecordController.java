package com.zb.kl.busi.controller;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.a2a.core.A2AChatRecordAble;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * @date 2025/9/20 18:55
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Tag(name = "会话历史", description = "会话历史")
@RequestMapping("/chatHistory")
@Slf4j
@RestController
public class A2AChatRecordController {
    @Resource
    private A2AChatRecordAble a2AChatRecordAble;

    @Value("${super.ai.abilityCode:18961714392032}")
    private String abilityCode;

    @Operation(summary = "会话列表",
            description = "会话列表",
            parameters = {@Parameter(name = "userId", description = "用户id", required = true, example = "189617"),
                    @Parameter(name = "entityCode", description = "实体编码", required = true, example = "ENTITY_pptest_dispatch")})
    @GetMapping("/list")
    public Response<List<Map<String, Object>>> list(String userId, String entityCode) {
        log.info("list,userId={} entityCode={}", userId, entityCode);

        List<Map<String, Object>> list = a2AChatRecordAble.list(entityCode, abilityCode, userId, null);

        log.info("list,list={}", list);

        return Response.success(list);
    }

    @Operation(summary = "获取会话详情",
            description = "获取会话详情",
            parameters = {@Parameter(name = "sessionId", description = "会话id", required = true, example = "Id_09221025"),
                    @Parameter(name = "entityCode", description = "实体编码", required = true, example = "ENTITY_pptest_dispatch")})
    @GetMapping("/getById")
    public Response<List<Map<String, Object>>> getById(String sessionId, String entityCode) {
        log.info("getById,sessionId={}", sessionId);

        List<Map<String, Object>> list = a2AChatRecordAble.get(sessionId, abilityCode, entityCode);

        log.info("getById,list={}", list);

        return Response.success(list);
    }

    @Operation(summary = "删除会话",
            description = "删除会话",
            parameters = {@Parameter(name = "sessionId", description = "会话id", required = true, example = "Id_09221025"),
                    @Parameter(name = "entityCode", description = "实体编码", required = true, example = "ENTITY_pptest_dispatch")})
    @GetMapping("/deleteById")
    public Response<Boolean> deleteById(String sessionId, String entityCode) {
        log.info("getById,sessionId={}", sessionId);

        boolean delete = a2AChatRecordAble.delete(sessionId, abilityCode, entityCode);

        log.info("deleteById,deleteById={}", delete);

        return Response.success(delete);
    }

}
