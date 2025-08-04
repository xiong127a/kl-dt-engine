package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.WorkPCService;
import com.zb.kl.config.WorkPCConfig;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.model.WorkPCStatusVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "分身机相关接口")
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/workpc")
public class WorkPCController {

    @Autowired
    private WorkPCService workPCService;

    @Operation(summary = "获取分身机信息，包括url、是否被锁定、及锁定用户的用户名",
            description = "获取分身机信息，包括url、是否被锁定、及锁定用户的用户名"
    )
    @GetMapping(value = "/getWorkpcConfig")
    public Response<WorkPCConfig> getWorkPCConfig() {
        return Response.success(workPCService.getWorkPCConfig());
    }

    @Operation(summary = "锁定分身机接口",
            description = "只有锁定分身机 才能获取分身机的使用权。" +
                    "（客户端需要以小于10秒的频次请求接口 用于锁定该分身机的使用权 超过10秒钟自动释放该分身机的占用状态）",
            parameters = {
                    @Parameter(name = "username", description = "用户名", required = true, example = "")
            }
    )
    @GetMapping(value = "/lock")
    public Response<WorkPCStatusVo> lock(String username) {
        return Response.success(workPCService.lock(username));
    }
}
