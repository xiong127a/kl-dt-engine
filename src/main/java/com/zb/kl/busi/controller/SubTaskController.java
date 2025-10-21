package com.zb.kl.busi.controller;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.a2a.core.SubTaskRecordAble;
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

@Tag(name = "查询任务状态", description = "查询任务状态")
@RequestMapping("/task")
@Slf4j
@RestController
public class SubTaskController {
    @Resource
    private SubTaskRecordAble taskRecordAble;

    @Value("${super.ai.abilityCode:18961714392032}")
    private String abilityCode;

    @Operation(summary = "查询任务状态",
            description = "查询任务状态",
            parameters = {
                    @Parameter(name = "taskId", description = "任务id", required = true, example = "189617"),
                    @Parameter(name = "entityCode", description = "规划智能体编码", required = true, example = "ENTITY_agent_161340_18515880953")})
    @GetMapping("/getById")
    public Response<List<Map<String, Object>>> getById(String taskId, String entityCode) {
        log.info("taskId={} entityCode = {}", taskId, entityCode);
        List<Map<String, Object>> taskStates = taskRecordAble.list(taskId, abilityCode, entityCode);

        log.info("list,list={}", taskStates);

        return Response.success(taskStates);
    }

}
