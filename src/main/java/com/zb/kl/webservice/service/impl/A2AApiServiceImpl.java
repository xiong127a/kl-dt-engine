package com.zb.kl.webservice.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtmetadata.a2a.core.*;
import com.zb.kl.kldtmetadata.a2a.domain.Method;
import com.zb.kl.kldtmetadata.a2a.domain.ValueError;
import com.zb.kl.kldtmetadata.a2a.domain.entity.*;
import com.zb.kl.kldtmetadata.a2a.domain.error.InvalidParamsError;
import com.zb.kl.kldtmetadata.a2a.domain.error.InvalidRequestError;
import com.zb.kl.kldtmetadata.a2a.domain.error.JsonRpcError;
import com.zb.kl.kldtmetadata.a2a.domain.error.TaskNotFoundError;
import com.zb.kl.kldtmetadata.a2a.domain.message.*;
import com.zb.kl.kldtmetadata.a2a.util.Util;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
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
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;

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
    protected TaskStore taskStore = new InMemoryTaskStore();
    protected PushNotificationSenderAuth pushNotificationSenderAuth;
    protected final Map<String, PushNotificationConfig> pushNotificationInfos = new HashMap<>();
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
            taskId = req.getParams().getId();
            Util.validate(validator, req);

            fluxResponse = taskManager.onSendTaskSubscribe(req).map(streamData -> {
                Message message = streamData.getMessage();
                Artifact artifact = streamData.getArtifact();
                TaskStatus taskStatus = new TaskStatus(streamData.getState(), message);
//                Task latestTask = this.updateStore(taskId, taskStatus, Collections.singletonList(artifact));
                // 6. send notification
//                this.sendTaskNotification(latestTask);

                // 7. artifact event
                if (artifact != null) {
                    TaskArtifactUpdateEvent taskArtifactUpdateEvent = new TaskArtifactUpdateEvent(taskId, artifact);
//                    this.enqueueEvent(taskId, taskArtifactUpdateEvent);
                }

                // 6. status event
                TaskStatusUpdateEvent taskStatusUpdateEvent = new TaskStatusUpdateEvent(taskId, taskStatus, streamData.isEndStream());
//                this.enqueueEvent(taskId, taskStatusUpdateEvent);
                return new SendTaskStreamingResponse(request.getId(), taskStatusUpdateEvent);
            });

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

    protected void sendTaskNotification(Task task) {
        if (this.pushNotificationSenderAuth == null) {
            log.warn("PushNotificationSenderAuth not be set");
            return;
        }
        if (!hasPushNotificationInfo(task.getId())) {
            log.info("No push notification info found for task: {}", task.getId());
            return;
        }
        PushNotificationConfig pushNotificationInfo = this.getPushNotificationInfo(task.getId());
        log.info("Notifying for task: {}, {}", task.getId(), task.getStatus().getState().getState());
        this.pushNotificationSenderAuth.sendPushNotification(pushNotificationInfo.getUrl(), task);
    }

    protected PushNotificationConfig getPushNotificationInfo(String taskId) {
        lock.lock();
        try {
            Task task = this.taskStore.query(taskId);
            if (task == null) {
                throw new ValueError("Task not found for " + taskId);
            }
            return this.pushNotificationInfos.get(taskId);
        } finally {
            lock.unlock();
        }
    }

    protected boolean hasPushNotificationInfo(String taskId) {
        return pushNotificationInfos.get(taskId) != null;
    }

    protected Task updateStore(String taskId, TaskStatus status, List<Artifact> artifacts) {
//        log.info("update Store: {}", taskId);
        lock.lock();
        try {
            Task task = this.taskStore.query(taskId);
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
            return task;
        } finally {
            lock.unlock();
        }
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
}
