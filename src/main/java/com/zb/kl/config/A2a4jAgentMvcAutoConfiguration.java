package com.zb.kl.config;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zb.kl.kldtmetadata.a2a.core.*;
import com.zb.kl.kldtmetadata.a2a.server.A2AServer;
import io.a2a.server.tasks.InMemoryTaskStore;
import io.a2a.server.tasks.TaskStore;
import io.a2a.spec.AgentCard;
import jakarta.validation.Validator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * @author PheonixHkbxoic
 */
@ConditionalOnClass(value = {AgentCard.class, TaskManager.class})
@Configuration
public class A2a4jAgentMvcAutoConfiguration {

    @ConditionalOnMissingBean(TaskStore.class)
    @ConditionalOnClass(InMemoryTaskStore.class)
    @Bean
    public InMemoryTaskStore inMemoryTaskStore() {
        return new InMemoryTaskStore();
    }

    @ConditionalOnMissingBean(TaskManager.class)
    @ConditionalOnClass(TaskManager.class)
    @Bean
    public TaskManager inMemoryTaskManager(AgentInvoker agentInvoker, A2AChatRecordAble a2AChatRecordAble, ObjectMapper objectMapper) {
        objectMapper.registerModule(new JavaTimeModule());
        return new InMemoryTaskManager(inMemoryTaskStore(), agentInvoker, a2AChatRecordAble,objectMapper);
    }

    @ConditionalOnMissingBean(ServerAdapter.class)
    @ConditionalOnClass(ServerAdapter.class)
    @Bean
    public WebMvcSseServerAdapter webMvcSseServerAdapter(TaskManager taskManager, Validator validator) {
        return new WebMvcSseServerAdapter(taskManager, validator);
    }

    @ConditionalOnMissingBean(A2AServer.class)
    @ConditionalOnClass(A2AServer.class)
    @Bean
    public A2AServer a2aServer(ServerAdapter serverAdapter) {
        return serverAdapter.getServer().start();
    }

    @Bean
    public RouterFunction<ServerResponse> routerFunctionA2A(WebMvcSseServerAdapter serverAdapter) {
        return serverAdapter.getRouterFunction();
    }

}
