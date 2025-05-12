package com.zb.kl.webservice.service.impl;

import cn.hutool.core.convert.Convert;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.zb.kl.a2a.StreamData;
import com.zb.kl.a2a.TaskStore;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.a2a.domain.Method;
import com.zb.kl.kldtmetadata.a2a.domain.entity.*;
import com.zb.kl.kldtmetadata.a2a.domain.error.InvalidParamsError;
import com.zb.kl.kldtmetadata.a2a.domain.error.MethodNotFoundError;
import com.zb.kl.kldtmetadata.a2a.domain.message.SendTaskRequest;
import com.zb.kl.kldtmetadata.a2a.domain.message.SendTaskResponse;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.BaseManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import com.zb.kl.webservice.service.A2AApiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.function.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;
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

    protected TaskStore taskStore;
    protected final ReentrantLock lock = new ReentrantLock();
    protected final ConcurrentMap<String, LinkedBlockingQueue<UpdateEvent>> sseEventQueueMap = new ConcurrentHashMap<>();
    boolean isClosing;
    private final BaseManager<DigitalTwin, TwinningDefinition> digitalTwinManager = DigitalTwinManager.getInstance();

    @DS("igniteBuilder")
    @Override
    public Object invokeTask(SendTaskRequest sendTaskRequest, String abilitycode, String twinCode, String entitycode, String accept, String userid, HttpServletResponse response) throws Exception {
        //请求方法类型,种类见Method类
        String method = sendTaskRequest.getMethod();

        DigitalTwin digitalTwin = digitalTwinManager.getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("Current engine has no [{}] digitalTwin", twinCode);
            return Mono.just(new SendTaskResponse(sendTaskRequest.getId(), new InvalidParamsError(String.format("Current engine [%s] has no this digitalTwin", twinCode))));
        }

        if (!digitalTwin.hasTwinEntity(entitycode)) {

            log.warn("DigitalTwinEntityCode doesn't exist in Ignite cache! entityCode = [{}]", entitycode);
            return Response.failure("DigitalTwinEntityCode doesn't exist in Ignite cache! entityCode = [" + entitycode + "]");
        }

        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                .twinCode(twinCode)
                .entityCode(entitycode)
                .entityDataId(entitycode)
                //.serviceCode(serviceCode)
                .build());

        ThreadLocalUtil.setAbilityCode(Convert.toStr(abilitycode));

        try {
            //查询任务
            if (Method.TASKS_GET.equalsIgnoreCase(method)) {

            }
            //执行任务
            else if (Method.TASKS_SEND.equalsIgnoreCase(method)) {
                return taskSend(sendTaskRequest, digitalTwin, entitycode, accept, userid, response);
            }
            //订阅任务
            else if (Method.TASKS_SENDSUBSCRIBE.equalsIgnoreCase(method)) {
                return taskSubscribe(sendTaskRequest, digitalTwin, entitycode, accept, userid, response);
            }
            //结束任务
            else if (Method.TASKS_CANCEL.equalsIgnoreCase(method)) {

            } else {
                return ServerResponse.badRequest().body(Mono.just(new MethodNotFoundError()));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            ThreadLocalUtil.clear();
        }

        return null;
    }

    /**
     * 调用孪生体服务
     * @param sendTaskRequest
     * @param digitalTwin
     * @param entityDataId
     * @param accept
     * @param userid
     * @param response
     * @return
     */
    private Object taskSend(SendTaskRequest sendTaskRequest, DigitalTwin digitalTwin, String entityDataId, String accept, String userid, HttpServletResponse response) {
        //如果不是这2个服务时直接返回
        /*if (!(serviceCode.equalsIgnoreCase("receiveTask") || serviceCode.equalsIgnoreCase("receiveSubscribe"))) {
            //return "";  // 或者返回其他自定义响应
            return Mono.just(new SendTaskResponse(sendTaskRequest.getId(), new InvalidParamsError("serviceCode只能是receiveTask或receiveSubscribe")));
        }*/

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
                Artifact artifact = Artifact.builder().name("answer").parts(List.of(new TextPart((String) text))).build();
                return List.of(artifact);
            });
            return monoRes.map(artifacts -> {
                // 5. save and notification
                Task taskCompleted = this.updateStore(ps.getId(), new TaskStatus(TaskState.COMPLETED), artifacts);
                //this.sendTaskNotification(taskCompleted);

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
     * @param sendTaskRequest
     * @param digitalTwin
     * @param entityDataId
     * @param accept
     * @param userid
     * @param response
     * @return
     */
    private Object taskSubscribe(SendTaskRequest sendTaskRequest, DigitalTwin digitalTwin, String entityDataId, String accept, String userid, HttpServletResponse response) {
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

            Object executeResult = digitalTwin.executeService("receiveSubscribe", kvCollection);

            this.initEventQueue(taskId, true);

            //检查Header中Accept是否设置了流式
            if (MediaType.TEXT_EVENT_STREAM_VALUE.equals(accept)) {
                Flux<String> flux = (Flux<String>) executeResult;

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
            }else{
                return Mono.just(new SendTaskResponse(sendTaskRequest.getId(), new InvalidParamsError("请求头Header中未设置Accept=text/event-stream")));
            }
        } catch (Exception e) {
            log.error("Execute entityName [{}] serviceCode [{}] error! Error reason is [{}]", entityDataId, "receiveSubscribe", e.getMessage(), e);
            return Mono.just(new SendTaskResponse(sendTaskRequest.getId(), new InvalidParamsError(String.format("Execute serviceCode [%s] error ! Error reason is [%s]", "receiveSubscribe", e.getMessage()))));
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
