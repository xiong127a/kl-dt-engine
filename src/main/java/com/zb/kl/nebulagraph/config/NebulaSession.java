package com.zb.kl.nebulagraph.config;

import com.vesoft.nebula.client.graph.net.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 配置全局唯一session链接
 **/
@Slf4j
@Component
public class NebulaSession {
    @Autowired
    NebulaGraphProperties nebulaGraphProperties;

    SessionPool sessionPool = null;

    @PostConstruct
    void init(){
        try {
            sessionPool = new SessionPool(nebulaGraphProperties.getMaxConnSize(), nebulaGraphProperties.getMinConnsSize(), nebulaGraphProperties.getHostAddresses(),
                    nebulaGraphProperties.getUserName(), nebulaGraphProperties.getPassword());
        }catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Bean
    public Session session() {
        return sessionPool.borrow();
    }

}
