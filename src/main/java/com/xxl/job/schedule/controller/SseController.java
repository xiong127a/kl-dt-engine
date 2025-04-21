package com.xxl.job.schedule.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.xxl.job.schedule.service.IJobInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-10
 */
@Slf4j
@Api(value = "定时任务（长连接）",tags = "定时任务（长连接）")
@RequestMapping("/exec/sse")
@RestController
public class SseController {
    public static final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    @Resource
    private IJobInfoService jobInfoService;

    private static final Thread heartbeatThread = new Thread(() -> {
        while (true) {
            emitters.forEach((key,  emitter) -> {
                try {
                    emitter.send(SseEmitter.event()
                            .name("heartbeat")
//                    .data("保持连接")
                            .data("保持连接", MediaType.APPLICATION_JSON)
                            .reconnectTime(5000)); // 5秒重连间隔
                    Thread.sleep(4500);
                } catch (IOException e) {
                   emitter.complete();
                   System.out.println(e.getMessage());
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });

        }
    });

    @GetMapping(value = "/connect3")
    public SseEmitter connect3() {
        SseEmitter emitter = new SseEmitter(300000L); // 30秒超时
        String clientId = UUID.randomUUID().toString();
        System.out.println(" 客户端连接clientId: " + clientId);

        emitter.onCompletion(()  -> {
            emitters.remove(clientId);
            System.out.println(" 客户端断开: " + clientId);
        });

        emitter.onError(e  -> {
            emitters.remove(clientId);
            System.out.println(" 连接错误: " + e.getMessage());
        });

        // 添加到连接池
        emitters.put(clientId,  emitter);

        // 发送心跳包
        sendHeartbeat(emitter);
//        heartbeatThread.start();
        return emitter;
    }

    @PostMapping(value = "/connect2", produces = MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8")
    public SseEmitter connect2() {
        SseEmitter emitter = new SseEmitter(300000L); // 30秒超时
        String clientId = UUID.randomUUID().toString();
        System.out.println(" 客户端连接clientId: " + clientId);

        emitter.onCompletion(()  -> {
            emitters.remove(clientId);
            System.out.println(" 客户端断开: " + clientId);
        });

        emitter.onError(e  -> {
            emitters.remove(clientId);
            System.out.println(" 连接错误: " + e.getMessage());
        });

        // 添加到连接池
        emitters.put(clientId,  emitter);

        // 发送心跳包
        sendHeartbeat(emitter);
        return emitter;
    }

    @ApiOperation(value = "长连接",notes = "定时任务长连接")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "clientId",value = "客户端id（用户id）",dataType = "String",required = true,example = "11")
    })
    @GetMapping(path = "/connect", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter handleSse(String clientId) {
        // 创建一个 SseEmitter 实例
        SseEmitter emitter = new SseEmitter(0L);
        String sessionId = IdUtil.simpleUUID();
        log.info("[CONNECT] -> clientId:{}, sessionId:{}, emitter.timeout:{}, time:{}", clientId, sessionId, emitter.getTimeout(), dateFormat.format(new Date()));
        // 创建一个定时任务，模拟服务器定时发送消息
        ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);
        executor.scheduleAtFixedRate(()  -> {
            try {
                // 构建 SSE 事件
                LocalDateTime now = LocalDateTime.now();
                SseEmitter.SseEventBuilder event = SseEmitter.event()
                        .data("Stay connected, Heartbeat from server at " + now)
                        .id(String.valueOf(System.currentTimeMillis()))
                        .name("Heartbeat");
                // 发送事件到客户端
                emitter.send(event);
            } catch (IOException e) {
                // 发生异常时，完成 SseEmitter 并设置异常信息
                emitter.completeWithError(e);
            }
        }, 0, 5, TimeUnit.SECONDS);

        // 当客户端断开连接或请求完成时，关闭定时任务并完成 SseEmitter
        emitter.onCompletion(()  -> {
            System.out.println("\n----------------------------------------completion:" + dateFormat.format(new Date()) + "\n");
            executor.shutdown();
        });
        emitter.onTimeout(()  -> {
            System.out.println("----------------------------------------timeout:" + dateFormat.format(new Date()) + "\n");
            jobInfoService.disconnect(clientId, sessionId, emitter);
            executor.shutdown();
            emitter.complete();
        });
        emitter.onError((e)  -> {
            System.out.println("----------------------------------------error:" + dateFormat.format(new Date()) + "\n" + e.getMessage());
            jobInfoService.disconnect(clientId, sessionId, emitter);
            executor.shutdown();
            emitter.completeWithError(e);
        });
        jobInfoService.connect(clientId, sessionId, emitter);

        return emitter;
    }

    @GetMapping("/send/{clientId}")
    public String send(@PathVariable("clientId") String clientId) {
        SseEmitter emitter = emitters.get(clientId);
        try {
            emitter.send(SseEmitter.event()
                    .name("message")
                    .data("新消息: " + dateFormat.format(new Date())));
        } catch (IOException e) {
            emitter.complete();
        }
        return "消息已广播";
    }

    @GetMapping(value = "/broadcast", produces = "application/json;charset=UTF-8")
    public String sendMessage() {
        emitters.forEach((key,  emitter) -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("message")
                        .data("新消息: " + dateFormat.format(new Date())));
            } catch (IOException e) {
                emitter.complete();
            }
        });
        return "消息已广播";
    }

    @Async
    protected void sendHeartbeat(SseEmitter emitter) {
//        while (true) {
            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
//                    .data("保持连接")
                        .data("保持连接", MediaType.APPLICATION_JSON_UTF8)
                        .reconnectTime(5000)); // 5秒重连间隔
            } catch (IOException e) {
                emitter.complete();
                System.out.println(e.getMessage());
//                break;
            }
//        }
    }
}
