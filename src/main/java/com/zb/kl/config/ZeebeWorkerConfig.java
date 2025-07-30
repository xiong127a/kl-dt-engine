//package com.zb.kl.config;
//
//import com.zb.kl.busi.service.ServiceTaskWorker;
//import io.camunda.zeebe.client.ZeebeClient;
//import io.camunda.zeebe.client.api.response.Topology;
//import io.camunda.zeebe.client.api.worker.JobWorker;
//import io.camunda.zeebe.spring.client.annotation.value.ZeebeWorkerValue;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.time.Duration;
//
///**
// * @Author: wyt
// * @CreateTime: 2025-07-17  16:07
// * @Description: TODO
// */
//@Configuration
//public class ZeebeWorkerConfig {
//
//    @Bean
//    public JobWorker workers(ZeebeClient client, ServiceTaskWorker worker){
//        // 用于定义任务工作者的基本配置参数。
//        ZeebeWorkerValue workerValue = new ZeebeWorkerValue();
//        // Camunda 流程引擎会根据 BPMN 文件中定义的 Service Task 的 type 属性来匹配相应的任务工作者。只有当 Service Task 的 type 与任务工作者的 type 相同时，
//        // Camunda 才会将该任务分配给这个工作者处理。
//        workerValue.setType("digitalTwinService");
//        // 为任务工作者指定一个业务上可识别的名称，方便管理和调试
//        workerValue.setName("digitalTwinService-name");
//        workerValue.setTimeout(Duration.ofMinutes(5));
//        // 设置该任务工作者最大同时处理的任务数为 3。控制并发度，防止系统过载，适用于资源有限或需要限制吞吐量的场景。
//        workerValue.setMaxJobsActive(3);
//        workerValue.setEnabled(true);
//
//        System.out.println("workerValue 注册");
//
//        try{
//            Topology topology = client.newTopologyRequest().send().join();
//            if (!topology.getBrokers().isEmpty()) {
//                System.out.println("Broker 已就绪: " + topology.getBrokers());
//            }
//        }catch (Exception e){
//            System.err.println("检查连接失败: " + e.getMessage());
//        }
//
//        return client.newWorker()
//                .jobType(workerValue.getType())// 监听的任务类型
//                .handler(worker)// JobHandler 处理任务的逻辑
//                .name(workerValue.getName())
//                .timeout(workerValue.getTimeout())
//                .maxJobsActive(workerValue.getMaxJobsActive())
//                .fetchVariables(workerValue.getFetchVariables())
//                // 调用 .open() 方法后，该 JobWorker 会向 Zeebe 服务端注册，表明自己可以处理指定类型的 Job
//                .open();
//    }
//}
