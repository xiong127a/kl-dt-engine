package com.zb.kl.busi.controller;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.skeleton.agent.CollaborativePlanningAgent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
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

    @Operation(summary = "查询任务状态",
            description = "查询任务状态",
            parameters = {@Parameter(name = "taskId", description = "任务id", required = true, example = "189617")})
    @GetMapping("/getById")
    public Response<List<Map<String, Object>>> list(String taskId) {
        log.info("taskId={}", taskId);

        CollaborativePlanningAgent collaborativePlanningAgent = (CollaborativePlanningAgent) DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null == collaborativePlanningAgent) {
            return Response.failure("协同规划智能体实例未初始化成功");
        }

        List<Map<String, Object>> taskStates = collaborativePlanningAgent.getTaskStates(taskId);

        if (null == taskStates){
            taskStates = new ArrayList<>();
        }
        log.info("list,list={}", taskStates);

        return Response.success(taskStates);
    }

}
