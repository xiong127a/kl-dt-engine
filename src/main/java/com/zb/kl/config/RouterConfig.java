package com.zb.kl.config;

import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.skeleton.agent.MagicAgent;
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
        var magicAgentVar = DigitalTwinManager.getInstance().getEntity("MagicAgent");
        MagicAgent magicAgent = (MagicAgent) magicAgentVar;
        return new WebMvcSseServerTransportProvider(magicAgent);
    }

    @Bean
    public RouterFunction<ServerResponse> routerFunction(WebMvcSseServerTransportProvider webMvcSseServerTransportProvider) {
        return webMvcSseServerTransportProvider.getRouterFunction();
    }


}
