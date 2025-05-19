package com.xxl.job.executor.mvc.controller;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller("IndexController2")
@EnableAutoConfiguration
@RequestMapping("/exec/index")
public class IndexController {

    @RequestMapping("/")
    @ResponseBody
    String index() {
        return "xxl job executor running.";
    }

}