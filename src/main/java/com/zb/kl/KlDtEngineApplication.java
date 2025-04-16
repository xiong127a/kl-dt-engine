package com.zb.kl;

import com.zb.kl.kldtskeleton.eventrouting.EventRouter;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

/**
 * @author lenovo
 */
@ComponentScan(basePackages = {
        "com.zb",   // 默认扫描路径
        "com.xxl"   // 添加需要扫描的包
})
@MapperScan(basePackages = {"com.xxl.job.schedule.mapper","com.xxl.job.admin.dao","com.zb.kl.mapper","com.zb.kl.kldtskeleton.mapper"})
@SpringBootApplication
@EnableSwagger2
@EnableScheduling
@EnableAsync
public class KlDtEngineApplication {

    public static void main(String[] args) throws Exception {
        SpringApplication.run(KlDtEngineApplication.class, args);
        EventRouter.getInstance().initialize();
        /*TODO：Need revmove when refactor*/
        ResourceManager.getInstance().initializeAllEntities();
        System.out.println("KlDtEngineApplication启动成功！");
    }

}
