package com.zb.kl.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "workpc")
public class WorkPCConfig {
    /**
     * # 分身机信息
     * workpc:
     *   # 分身机vnc访问url
     *   url: http://192.168.1.64:8006
     *   # 分身机使用状态接口
     *   api-status: http://127.0.0.1:7667/kunlun/workpc/getWorkpcInfo
     *   # 分身锁定接口
     *   api-lock: http://127.0.0.1:7667/kunlun/workpc/lock
     */

    @Schema(description = "分身机vnc访问url")
    private String url;

    @Schema(description = "分身锁定接口")
    private String lockApi;
}


