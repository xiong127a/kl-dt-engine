package com.zb.kl.busi.controller;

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
    public boolean getExplorationWork(){
        return workState;
    }
}
