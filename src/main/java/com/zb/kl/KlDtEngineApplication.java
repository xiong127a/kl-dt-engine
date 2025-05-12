package com.zb.kl;

import com.zb.kl.busi.controller.ExplorationWorkController;
import com.zb.kl.kldtskeleton.eventrouting.EventRouter;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
//import com.zb.kl.mcp.server.WeatherService;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @author lenovo
 */
@ComponentScan(basePackages = {
        "com.zb"   // 默认扫描路径
})
@MapperScan(basePackages = {"com.zb.kl.mapper","com.zb.kl.kldtskeleton.mapper"})
@SpringBootApplication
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

//    @Bean
//    public ToolCallbackProvider weatherTools(WeatherService weatherService) {
//        return MethodToolCallbackProvider.builder().toolObjects(weatherService).build();
//    }

}
