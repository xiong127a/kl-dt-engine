package com.zb.kl.nebulagraph.config;

import com.vesoft.nebula.client.graph.net.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

/**
 * 配置全局唯一session链接
 **/
@Slf4j
@Component
public class NebulaSession {
    @Autowired
    NebulaGraphProperties nebulaGraphProperties;

    @Bean
    public Session session() throws Exception {
        try {
            //SessionPool sessionPool = new SessionPool(nebulaGraphProperties.getMaxConnSize(), nebulaGraphProperties.getMinConnsSize(), nebulaGraphProperties.getHostAddresses().get(0),
            SessionPool sessionPool = new SessionPool(nebulaGraphProperties.getMaxConnSize(), nebulaGraphProperties.getMinConnsSize(), nebulaGraphProperties.getHostAddresses(),
                    nebulaGraphProperties.getUserName(), nebulaGraphProperties.getPassword());
            return sessionPool.borrow();
        } catch (Exception e) {
            log.error("NebulaSession异常,e={}", e);
            return null;
        }
    }

}
