package com.zb.kl.config;

import com.xxl.job.admin.configuration.JobAdminAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-16
 */
@Configuration
//@AutoConfigureAfter(WebMvcAutoConfiguration.class)
//@EnableConfigurationProperties(EasyPoiProperties.class)

//@AutoConfigureAfter(JobAdminAutoConfiguration.class)
//@ConditionalOnBean(JobAdminAutoConfiguration.class)

//easy.poi.base.enable 不存在默认为true，若存在==true则创建，否则==false不创建
@ConditionalOnProperty(prefix = "job-admin", name = "enable", matchIfMissing = false)
@ComponentScan(basePackages = {"com.xxl.job.executor", "com.xxl.job.schedule"})
@MapperScan(basePackages = {"com.xxl.job.schedule.mapper"})

public class JobAdminConfig {
}
