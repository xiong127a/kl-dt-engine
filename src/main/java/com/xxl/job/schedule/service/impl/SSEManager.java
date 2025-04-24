package com.xxl.job.schedule.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-15
 */
@Slf4j
@Component
public class SSEManager {

    private static final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public void add(String clientId, SseEmitter sseEmitter) {
        emitters.put(clientId, sseEmitter);
    }

    public SseEmitter get(String clientId) {
        return emitters.get(clientId);
    }

    public void remove(String clientId, SseEmitter sseEmitter) {
        emitters.remove(clientId);
    }

//    private static final ConcurrentHashMap<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
//
//    public void add(String clientId, SseEmitter sseEmitter) {
//        List<SseEmitter> tempList = emitters.computeIfAbsent(clientId, v -> new ArrayList<>());
//        tempList.add(sseEmitter);
//    }
//
//    public List<SseEmitter> get(String clientId) {
//        return emitters.get(clientId);
//    }
//
//    public void remove(String clientId, SseEmitter sseEmitter) {
//        List<SseEmitter> tempList = emitters.get(clientId);
//        if (tempList != null) {
//            tempList.remove(sseEmitter);
//        }
//        if (tempList != null && tempList.isEmpty()) {
//            emitters.remove(clientId);
//        }
//    }
}
