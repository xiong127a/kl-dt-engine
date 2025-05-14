package com.zb.kl.webservice.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtmetadata.a2a.core.*;
import com.zb.kl.kldtmetadata.a2a.domain.Method;
import com.zb.kl.kldtmetadata.a2a.domain.entity.*;
import com.zb.kl.kldtmetadata.a2a.domain.error.InvalidParamsError;
import com.zb.kl.kldtmetadata.a2a.domain.error.InvalidRequestError;
import com.zb.kl.kldtmetadata.a2a.domain.error.JsonRpcError;
import com.zb.kl.kldtmetadata.a2a.domain.error.TaskNotFoundError;
import com.zb.kl.kldtmetadata.a2a.domain.message.*;
import com.zb.kl.kldtmetadata.a2a.util.Util;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.agent.NewAiAgentInvoker;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import com.zb.kl.webservice.service.A2AApiService;
import jakarta.annotation.Resource;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.function.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * A2A服务
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
@Transactional
@DS("igniteBuilder")
public class A2AApiServiceImpl implements A2AApiService {
    String EVENT_MESSAGE = "message";
    @Resource
    private Validator validator;
    protected TaskManager taskManager;
    protected final ReentrantLock lock = new ReentrantLock();
    protected final ConcurrentMap<String, LinkedBlockingQueue<UpdateEvent>> sseEventQueueMap = new ConcurrentHashMap<>();
    boolean isClosing;
    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private ObjectMapper objectMapper;

    @DS("igniteBuilder")
    @Override
    public Object invokeTask(JsonRpcRequest<?> jsonRpcRequest, String abilitycode, String entitycode, String userid) throws Exception {
        if (null == taskManager) {
            taskManager = new InMemoryTaskManager(new InMemoryTaskStore(),
                    new PushNotificationSenderAuth(),
                    SpringContextUtil.getBean(NewAiAgentInvoker.class));
        }

        DigitalTwinEntity entity = digitalTwinEntityMapper.selectOne(Wrappers.lambdaQuery(DigitalTwinEntity.class)
                .eq(DigitalTwinEntity::getEntityCode, entitycode)
                .eq(DigitalTwinEntity::getAbilityCode, abilitycode));

        if (null == entity) {
            log.error(entitycode + "实体不存在");
            throw new RuntimeException("实体不存在");
        }
        //请求方法类型,种类见Method类
        String twinCode = entity.getTwinCode();
        twinCode = "NewAiAgent";
        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", twinCode);
            return jsonRpcResponse(jsonRpcRequest, entity);
        }

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                .abilityCode(abilitycode)
                .twinCode(twinCode)
                .entityCode(entitycode)
                .entityDataId(entitycode)
                //.serviceCode(serviceCode)
                .build());

        try {
            return handleMessage(jsonRpcRequest);

            /*//查询任务
            if (Method.TASKS_GET.equalsIgnoreCase(method)) {

            }
            //执行任务
            else if (Method.TASKS_SEND.equalsIgnoreCase(method)) {

                SendTaskRequest sendTaskRequest = objectMapper.convertValue(jsonRpcRequest, SendTaskRequest.class);
                return taskSend(sendTaskRequest, digitalTwin, entitycode, userid);
            }
            //订阅任务
            else if (Method.TASKS_SENDSUBSCRIBE.equalsIgnoreCase(method)) {
                SendTaskStreamingRequest taskStreamingRequest = objectMapper.convertValue(jsonRpcRequest, SendTaskStreamingRequest.class);
                return taskSubscribe(taskStreamingRequest, digitalTwin, entitycode, userid, response);
            }
            //发送订阅任务
            else if (Method.TASKS_PUSHNOTIFICATION_SET.equalsIgnoreCase(method)) {

            }
            //接收订阅任务
            else if (Method.TASKS_PUSHNOTIFICATION_GET.equalsIgnoreCase(method)) {

            }
            //结束任务
            else if (Method.TASKS_CANCEL.equalsIgnoreCase(method)) {

            } else {
                //未找到对应方法
                return ServerResponse.badRequest().body(Mono.just(new MethodNotFoundError()));
            }*/
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    public Object handleRequestSse(JsonRpcRequest<?> request) {
        Object fluxResponse = null;
        String taskId;
        if (Method.TASKS_SENDSUBSCRIBE.equalsIgnoreCase(request.getMethod())) {
            SendTaskStreamingRequest req = objectMapper.convertValue(request, new TypeReference<>() {
            });
            Util.validate(validator, req);
            fluxResponse = taskManager.onSendTaskSubscribe(req);
//            fluxResponse = taskSubscribe(req, digitalTwinManager.getEntity("NewAiAgent"), "ENTITY_CSAIAGENT", "userId", null);
            taskId = req.getParams().getId();
        } else if (Method.TASKS_RESUBSCRIBE.equalsIgnoreCase(request.getMethod())) {
            TaskResubscriptionRequest req = objectMapper.convertValue(request, new TypeReference<>() {
            });
            Util.validate(validator, req);
            fluxResponse = taskManager.onResubscribeTask(req);
            taskId = req.getParams().getId();
        } else {
            //TODO
//            return ServerResponse.badRequest().body(new MethodNotFoundError());
        }
        return fluxResponse;


        // exception return rpcResponse
       /* return monoResponse
                // business error return status ok
                .flatMap(error -> Mono.just(ServerResponse.ok().body(error)))
                // sse response
                .switchIfEmpty(Mono.fromSupplier(() -> ServerResponse.sse(sseBuilder -> {
                    sseBuilder.onComplete(() -> log.debug("SSE connection completed for request: {}", request.getId()));
                    sseBuilder.onTimeout(() -> log.debug("SSE connection timed out for request: {}", request.getId()));

                    // sse handle
                    taskManager.dequeueEvent(taskId)
                            .subscribeOn(Schedulers.boundedElastic())
                            .doOnError(sseBuilder::error)
                            .doOnComplete(sseBuilder::complete)
                            .subscribe(updateEvent -> {
                                log.debug("dequeueEvent taskId: {}, updateEvent: {}", taskId, updateEvent);
                                this.sendMessage(sseBuilder, taskId, new SendTaskStreamingResponse(request.getId(), updateEvent));
                            });
                })))
                .block();*/
    }

    public Mono<? extends JsonRpcResponse<?>> handleRequest(JsonRpcRequest<?> request) {
        Mono<? extends JsonRpcResponse<?>> response = null;
        if (Method.TASKS_GET.equalsIgnoreCase(request.getMethod())) {
            GetTaskRequest req = objectMapper.convertValue(request, new TypeReference<>() {
            });
            Util.validate(validator, req);
            response = taskManager.onGetTask(req);
        } else if (Method.TASKS_SEND.equalsIgnoreCase(request.getMethod())) {
            SendTaskRequest req = objectMapper.convertValue(request, new TypeReference<>() {
            });
            Util.validate(validator, req);
            response = taskManager.onSendTask(req);
        } else if (Method.TASKS_CANCEL.equalsIgnoreCase(request.getMethod())) {
            CancelTaskRequest req = objectMapper.convertValue(request, new TypeReference<>() {
            });
            Util.validate(validator, req);
            response = taskManager.onCancelTask(req);
        } else {
            //TODO
//            return ServerResponse.badRequest().body(Mono.just(new MethodNotFoundError()));

        }
        return response;
    }

    private Object handleMessage(JsonRpcRequest<?> req) {
        try {
            // streaming request
            if (Method.isSse(req.getMethod())) {
                return this.handleRequestSse(req);
            }

            // common request
            return handleRequest(req);
        } catch (IllegalArgumentException | IllegalStateException | ValidationException e) {
            log.error("invalid request error: {}", e.getMessage(), e);
            return new InvalidRequestError(e.getMessage());
        } catch (Exception e) {
            log.error("handle request error: {}", e.getMessage(), e);
            return new InternalError();
        }
    }

    public void sendMessage(ServerResponse.SseBuilder sseBuilder, String sessionId, JsonRpcMessage message) {
        try {
            sseBuilder.id(sessionId).event(EVENT_MESSAGE).data(message);
        } catch (Exception e) {
            log.error("Failed to send message to session {}: {}", sessionId, e.getMessage());
            sseBuilder.error(e);
        }
    }

    private JsonRpcResponse<?> jsonRpcResponse(JsonRpcRequest<?> jsonRpcRequest, DigitalTwinEntity entity) {
        String method = jsonRpcRequest.getMethod();
        //查询任务
        if (Method.TASKS_GET.equalsIgnoreCase(method)) {
            GetTaskRequest getTaskRequest = objectMapper.convertValue(jsonRpcRequest.getParams(), GetTaskRequest.class);
            return new GetTaskResponse(getTaskRequest.getId(), new TaskNotFoundError());
        }
        //执行任务
        else if (Method.TASKS_SEND.equalsIgnoreCase(method)) {
            SendTaskRequest sendTaskRequest = objectMapper.convertValue(jsonRpcRequest.getParams(), SendTaskRequest.class);
            return new SendTaskResponse(sendTaskRequest.getId(), new JsonRpcError().setMessage("引擎中未找到" + entity.getTwinCode() + "孪生体"));
        }
        //订阅任务
        else if (Method.TASKS_SENDSUBSCRIBE.equalsIgnoreCase(method)) {
            SendTaskStreamingRequest taskStreamingRequest = objectMapper.convertValue(jsonRpcRequest.getParams(), SendTaskStreamingRequest.class);
            return new SendTaskStreamingResponse(taskStreamingRequest.getId(), new JsonRpcError().setMessage("引擎中未找到" + entity.getTwinCode() + "孪生体"));
        }
        //发送订阅任务
        else if (Method.TASKS_PUSHNOTIFICATION_SET.equalsIgnoreCase(method)) {
            return null;
        }
        //接收订阅任务
        else if (Method.TASKS_PUSHNOTIFICATION_GET.equalsIgnoreCase(method)) {
            return null;
        }
        //结束任务
        else if (Method.TASKS_CANCEL.equalsIgnoreCase(method)) {
            CancelTaskRequest cancelTaskRequest = objectMapper.convertValue(jsonRpcRequest.getParams(), CancelTaskRequest.class);
            return new CancelTaskResponse(cancelTaskRequest.getId(), new JsonRpcError().setMessage("引擎中未找到" + entity.getTwinCode() + "孪生体"));
        } else {

            //未找到对应方法
            return new JsonRpcResponse<>(null, new InvalidParamsError("未找到对应方法"));
        }
    }

    /**
     * 调用孪生体服务
     * @param sendTaskRequest
     * @param digitalTwin
     * @param entityDataId
     * @param userid
     * @return
     */
    private Object taskSend(SendTaskRequest sendTaskRequest, DigitalTwin digitalTwin, String entityDataId, String userid) {
        //提取出用户问题
        String userQuery = this.extractUserQuery(sendTaskRequest.getParams());
        //任务参数
        TaskSendParams ps = sendTaskRequest.getParams();
        //任务id
        String taskId = ps.getId();
        String sessionId = ps.getSessionId();

        try {
            KVCollection kvCollection = new KVCollection();
            kvCollection.put("task", new BasicString(userQuery));
            kvCollection.put("userId", new BasicString(userid));
            kvCollection.put("sessionId", new BasicString(sessionId));

            Object executeResult = digitalTwin.executeService("receiveTask", kvCollection);

            //执行任务：非流式,返回:Mono<? extends JsonRpcResponse<?>>
            Mono<String> receiveTaskRes = (Mono<String>) executeResult;
            Mono<List<Artifact>> monoRes = receiveTaskRes.map(text -> {
                Artifact artifact = Artifact.builder().name("answer").parts(List.of(new TextPart(text))).build();
                return List.of(artifact);
            });
            return monoRes.map(artifacts -> {
                // 5. save and notification
                Task taskCompleted = this.updateStore(ps.getId(), new TaskStatus(TaskState.COMPLETED), artifacts);
//                this.sendTaskNotification(taskCompleted);

                // 6. return task snapshot
                /*int historyLength = ps.getHistoryLength() == null || ps.getHistoryLength() < 0 ? agentInvoker.returnTaskHistoryNum() : ps.getHistoryLength();
                Task taskSnapshot = this.appendTaskHistory(taskCompleted, historyLength);
                return new SendTaskResponse(taskSnapshot);*/
                return new SendTaskResponse(taskCompleted);
            });
        } catch (Exception e) {
            log.error("Execute entityName [{}] serviceCode [{}] error! Error reason is [{}]", entityDataId, "receiveTask", e.getMessage(), e);
            return Mono.just(new SendTaskResponse(sendTaskRequest.getId(), new InvalidParamsError(String.format("Execute serviceCode [%s] error ! Error reason is [%s]", e.getMessage()))));
        }
    }

    /**
     * 订阅任务
     * @param taskStreamingRequest
     * @param digitalTwin
     * @param entityDataId
     * @param userid
     * @param response
     * @return
     */
    private Object taskSubscribe(SendTaskStreamingRequest taskStreamingRequest, DigitalTwin digitalTwin, String entityDataId, String userid, HttpServletResponse response) {
        //提取出用户问题
        String userQuery = this.extractUserQuery(taskStreamingRequest.getParams());
        //任务参数
        TaskSendParams ps = taskStreamingRequest.getParams();
        //任务id
        String taskId = ps.getId();
        String sessionId = ps.getSessionId();

        try {
            KVCollection kvCollection = new KVCollection();
            kvCollection.put("task", new BasicString(userQuery));
            kvCollection.put("userId", new BasicString(userid));
            kvCollection.put("sessionId", new BasicString(sessionId));

            Flux<String> flux = (Flux<String>) digitalTwin.executeService("receiveSubscribe", kvCollection);

            this.initEventQueue(taskId, true);

            return flux.map(text -> {
                        Message message = Message.builder().role(Role.AGENT).parts(List.of(new TextPart((String) text))).build();
                        return StreamData.builder().state(TaskState.WORKING).message(message).endStream(false).build();
                    })
                    // append last StreamData to complete flux
                    .concatWithValues(StreamData.builder()
                            .state(TaskState.COMPLETED)
                            .message(Message.builder().role(Role.AGENT).parts(List.of(new TextPart(""))).build())
                            .endStream(true)
                            .build());

        } catch (Exception e) {
            log.error("Execute entityName [{}] serviceCode [{}] error! Error reason is [{}]", entityDataId, "receiveSubscribe", e.getMessage(), e);
            return Mono.just(new SendTaskResponse(taskStreamingRequest.getId(), new InvalidParamsError(String.format("Execute serviceCode [%s] error ! Error reason is [%s]", "receiveSubscribe", e.getMessage()))));
        }
    }

    protected LinkedBlockingQueue<UpdateEvent> initEventQueue(String taskId, boolean resubscribe) {
        LinkedBlockingQueue<UpdateEvent> queue = sseEventQueueMap.get(taskId);
        if (queue == null) {
            /*if (resubscribe) {
                throw new ValueError("Task not found for resubscription");
            }*/
            queue = new LinkedBlockingQueue<>();
            sseEventQueueMap.put(taskId, queue);
        }
        return queue;
    }

    /**
     * 从part中提取出用户问题
     * {"jsonrpc":"2.0","id":1,"method":"tasks/send","params":{"id":"de38c76d-d54c-436c-8b9f-4c2703648d64","message":{"role":"user","parts":[{"type":"text","text":"tell me a joke"}]},"metadata":{}}}
     *
     * @param ps
     * @return
     */
    String extractUserQuery(TaskSendParams ps) {
        List<Part> parts = ps.getMessage().getParts();
        return parts.stream()
                .filter(p -> p instanceof TextPart)
                .map(p -> ((TextPart) p).getText())
                .collect(Collectors.joining("\n"));
    }

    protected Task updateStore(String taskId, TaskStatus status, List<Artifact> artifacts) {
//        log.info("update Store: {}", taskId);
        lock.lock();
        try {
            /*Task task = this.taskStore.query(taskId);
            if (task == null) {
                log.error("Task not found for updating the task: {}", taskId);
                throw new ValueError("Task not found: " + taskId);
            }
            task.setStatus(status);
            if (status.getMessage() != null) {
                task.getHistory().add(status.getMessage());
            }
            if (artifacts != null && !artifacts.isEmpty()) {
                if (task.getArtifacts() == null) {
                    task.setArtifacts(new ArrayList<>());
                }
                task.getArtifacts().addAll(artifacts);
            }
            this.taskStore.update(task);
            return task;*/


            Task task = new Task();
            task.setId(taskId);
            task.setStatus(status);
            if (status.getMessage() != null) {
                task.getHistory().add(status.getMessage());
            }
            if (artifacts != null && !artifacts.isEmpty()) {
                if (task.getArtifacts() == null) {
                    task.setArtifacts(new ArrayList<>());
                }
                task.getArtifacts().addAll(artifacts);
            }
            return task;
        } finally {
            lock.unlock();
        }
    }

    protected void enqueueEvent(String taskId, UpdateEvent updateEvent) {
        log.debug("enqueueEvent taskId: {}, updateEvent: {}", taskId, updateEvent);
        LinkedBlockingQueue<UpdateEvent> queue = sseEventQueueMap.get(taskId);
        if (queue == null) {
            throw new RuntimeException("queue not init, taskId: " + taskId);
        }
        if (isClosing) {
            throw new RuntimeException("server is closing");
        }
        queue.offer(updateEvent);
    }

}
