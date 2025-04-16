package com.xxl.job.schedule.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-15
 */
public interface IJobInfoService {

    void connect(String clientId, SseEmitter sseEmitter);

    void disconnect(String clientId, SseEmitter sseEmitter);
}
