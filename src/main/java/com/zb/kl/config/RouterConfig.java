package com.zb.kl.config;

import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.agent.MagicAgent;
import io.modelcontextprotocol.server.transport.WebMvcSseServerTransportProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
//边缘端时才使用MCP,server端时不加载
//@ConditionalOnProperty(prefix = "ignite.edge", name = "executeModel", havingValue = "edge", matchIfMissing = false)
@Configuration
public class RouterConfig {

    private static final String MESSAGE_ENDPOINT = "/mcp/message";

    @Bean
    public WebMvcSseServerTransportProvider webMvcSseServerTransportProvider() {
        var magicAgentVar = DigitalTwinManager.getInstance().getEntity("MagicAgent");
        if (magicAgentVar instanceof RemoteDigitalTwin){
            return null;
        }
        MagicAgent magicAgent = (MagicAgent) magicAgentVar;
        return new WebMvcSseServerTransportProvider(magicAgent);
    }

    @Bean
    public RouterFunction<ServerResponse> routerFunction(WebMvcSseServerTransportProvider webMvcSseServerTransportProvider) {
        return webMvcSseServerTransportProvider.getRouterFunction();
    }


}
