package com.zb.kl;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

@MapperScan(basePackages = {"com.zb.kl.busi.demo.mapper"})
@SpringBootApplication
@EnableSwagger2
public class KlDtCommonsApplication {

    public static void main(String[] args) {
        SpringApplication.run(KlDtCommonsApplication.class, args);
    }

}
