package com.zb.kl.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @date 2025/10/28 10:55
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")            // ① 对哪些路径生效
                .allowedOriginPatterns("*")             // ② 允许哪个“源”
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // ③ 允许哪些 HTTP 方法
                .allowedHeaders("*")                    // ④ 允许哪些请求头
                .allowCredentials(true)                 // ⑤ 是否让浏览器带上Cookie/Authorization
                .maxAge(3600);                          // ⑥ 预检 OPTIONS 结果缓存多久
    }
}