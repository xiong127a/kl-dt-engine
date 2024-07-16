package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.IgniteCacheService;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@Slf4j
@Api(value = "ignite测试接口",tags = "ignite测试接口")
@RestController
@RequestMapping("/igniteTest")
public class IgniteController {

    @Resource
    private IgniteCacheService igniteCacheService;

    @GetMapping(value = "/setAngGetCacheTest")
    public Response setAngGetCacheTest() {
        igniteCacheService.put("name", "yjh");

        igniteCacheService.get("name");
        return null;
    }

    @ApiOperation(value = "setCache",notes = "setCache")
    @GetMapping(value = "/setCache/{key}/{value}")
    public Response setCache(@PathVariable("key") String key, @PathVariable("value") String value) {
        igniteCacheService.put(key, value);
        return null;
    }

    @ApiOperation(value = "getCache",notes = "getCache")
    @GetMapping(value = "/getCache/{key}")
    public Response getCache(@PathVariable("key") String key) {
        Object value = igniteCacheService.get(key);
        return Response.success(value);
    }

}
