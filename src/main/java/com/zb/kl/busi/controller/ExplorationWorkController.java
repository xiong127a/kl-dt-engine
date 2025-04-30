package com.zb.kl.busi.controller;

import com.zb.kl.kldtcommons.utils.response.Response;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @date 2025/4/29 15:40
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@RequestMapping("/exploration")
@RestController
public class ExplorationWorkController {
    public static boolean workState = false;

    @RequestMapping("/getExplorationWork")
    public Response<Boolean> getExplorationWork() {
        return Response.success(workState);
    }
}
