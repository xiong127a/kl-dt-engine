package com.zb.kl.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtskeleton.skeleton.agent.MagicDesk;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import io.modelcontextprotocol.server.transport.WebMvcSseServerTransportProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * .
 *
 * @author qianyue
 * @since 2025-05-16
 */
@Configuration
public class RouterConfig {

    private static final String MESSAGE_ENDPOINT = "/mcp/message";

    @Bean
    public WebMvcSseServerTransportProvider webMvcSseServerTransportProvider() {
        MagicDesk magicDesk = SpringContextUtil.getBean(MagicDesk.class);
        return new WebMvcSseServerTransportProvider(magicDesk);
//        return new WebMvcSseServerTransportProvider(new ObjectMapper(), MESSAGE_ENDPOINT);
    }

    @Bean
    public RouterFunction<ServerResponse> routerFunction(WebMvcSseServerTransportProvider webMvcSseServerTransportProvider) {
        return webMvcSseServerTransportProvider.getRouterFunction();
    }


}
