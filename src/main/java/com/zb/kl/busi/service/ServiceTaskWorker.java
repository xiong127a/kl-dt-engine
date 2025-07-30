//package com.zb.kl.busi.service;
//
//import cn.hutool.core.util.IdUtil;
//import cn.hutool.json.JSONObject;
//import cn.hutool.json.JSONUtil;
//import com.zb.kl.kldtcommons.entity.ZeebeServiceTaskResult;
//import com.zb.kl.kldtcommons.utils.response.Response;
//import com.zb.kl.kldtskeleton.mapper.ZeebeServiceTaskResultMapper;
//import io.camunda.zeebe.client.api.response.ActivatedJob;
//import io.camunda.zeebe.client.api.worker.JobClient;
//import io.camunda.zeebe.client.api.worker.JobHandler;
//import org.springframework.stereotype.Component;
//
//import java.util.Date;
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * @Author: wyt
// * @CreateTime: 2025-07-17  14:26
// * @Description: TODO
// */
//@Component
//public class ServiceTaskWorker implements JobHandler {
//
//
//    private final DigitalTwinApiService digitalTwinApiService;
//    private final ZeebeServiceTaskResultMapper zeebeServiceTaskResultMapper;
//    public ServiceTaskWorker(DigitalTwinApiService digitalTwinApiService, ZeebeServiceTaskResultMapper zeebeServiceTaskResultMapper) {
//        this.digitalTwinApiService = digitalTwinApiService;
//        this.zeebeServiceTaskResultMapper = zeebeServiceTaskResultMapper;
//    }
//
//    @Override
//    public void handle(JobClient client, ActivatedJob job) {
//        // camunda modeler -> Headers
//        Map<String, String> headers = job.getCustomHeaders();
//        // camunda modeler -> Inputs
//        Map<String, Object> variables = job.getVariablesAsMap();
//
//        System.out.println("headers: " + headers);
//        System.out.println("variables: " + variables);
//        if(headers == null || headers.isEmpty()){
//            client.newFailCommand(job.getKey())
//                    .retries(0)
//                    .errorMessage("headers is null")
//                    .send()
//                    .join();
//            return;
//        }
//
//        String abilityCode = headers.get("abilityCode");
//        String twinCode = headers.get("twinCode");
//        String entityCode = headers.get("entityCode");
//        String serviceCode = headers.get("serviceCode");
//        if(variables == null){
//            variables = new HashMap<>();
//        }
//        variables.put("abilityCode", abilityCode);
//        variables.put("entityCode", entityCode);
//
//        // 获取上一个节点的任务结果
//        Object preNodeId = variables.get("preNodeId");
//        if(preNodeId != null){
//            System.out.println("============上一个节点preNodeId【"+ preNodeId +"】=============");
//            ZeebeServiceTaskResult taskResult = zeebeServiceTaskResultMapper.selectById(preNodeId.toString());
//            variables.put("taskResult", taskResult.getTaskResult());
//        }
//
//        try{
//            String currNodeId = IdUtil.getSnowflakeNextId()+"";
//            Object result = digitalTwinApiService.invokeDigitalTwinService(variables, twinCode, serviceCode, null, null, null);
//            if(result instanceof Response response){
//                JSONObject jsonObject = JSONUtil.parseObj(result);
//                if(response.getCode() == Response.COMMON_SUCCESS){
//                    result = jsonObject.getByPath("data.data[0].result");
//                    if(result != null){
//                        Map<String, Object> nextVariables = new HashMap<>();
//                        // 最后一个节点，将结果传入最后的end节点
//                        Object isLast = variables.get("isLast");
//                        if(isLast != null && isLast.equals(true)){
//                            nextVariables.put("result",  result);
//                        }
//                        nextVariables.put("preNodeId", currNodeId);
//                        // 通知 Zeebe 引擎，当前 Worker 已成功处理该任务，流程可以继续推进到下一个节点
//                        client.newCompleteCommand(job.getKey())
//                                // 传入 valid 变量
//                                .variables(nextVariables)
//                                // 异步发送命令到 Zeebe Broker
//                                .send();
//                    }else{
//                        client.newCompleteCommand(job.getKey()).send();
//                    }
//                }else{
//                    client.newFailCommand(job.getKey())
//                            .retries(0)
//                            .errorMessage(response.getMessage())
//                            .send();
//                }
//                // 结果入库
//                ZeebeServiceTaskResult taskResult = new ZeebeServiceTaskResult();
//                taskResult.setId(currNodeId)
//                        .setElementId(job.getElementId())
//                        .setProcessInstanceKey(job.getProcessInstanceKey()+"")
//                        .setHeaders(job.getCustomHeaders().toString())
//                        .setVariables(job.getVariables())
//                        .setTaskResult(jsonObject.toString())
//                        .setCreateTime(new Date());
//                zeebeServiceTaskResultMapper.insert(taskResult);
//            }else{
//                // 逻辑暂定
//                client.newFailCommand(job.getKey())
//                        .retries(0)
//                        .errorMessage("其他数据类型")
//                        .send();
//            }
//        }catch (Exception e){
//            e.printStackTrace();
//            client.newFailCommand(job.getKey())
//                    .retries(0)
//                    .errorMessage(e.getMessage())
//                    .send()
//                    .join();
//        }
//    }
//}
