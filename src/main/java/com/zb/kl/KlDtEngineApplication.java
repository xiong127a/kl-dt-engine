package com.zb.kl;

import com.zb.kl.busi.controller.ExplorationWorkController;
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
        "com.zb"   // 默认扫描路径
})
@MapperScan(basePackages = {"com.zb.kl.mapper","com.zb.kl.kldtskeleton.mapper"})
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

        ExplorationWorkController.workState = true;
        System.out.println("KlDtEngineApplication启动成功！");
    }

}
