package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


/**
 * @date 2024/3/13 17:31
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@RestController
@RequestMapping("/kafka")
@RequiredArgsConstructor
@Slf4j
public class KafkaController {
    private static final String SUCCESS_LOG = "send successful!";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @RequestMapping("/sendMsg/{topic}")
    @ResponseBody
    public String sendMsg(@PathVariable("topic") String topic, @RequestBody Map<String, Object> content) throws JsonProcessingException {
        kafkaTemplate.send(topic, objectMapper.writeValueAsString(content));

        log.info(SUCCESS_LOG);

        return SUCCESS_LOG;
    }

    @RequestMapping("/sendMsg2/{topic}")
    @ResponseBody
    public String sendMsg2(@PathVariable("topic") String topic, @RequestBody List<Map<String, Object>> list) throws JsonProcessingException {
        kafkaTemplate.send(topic, objectMapper.writeValueAsString(list));

        log.info(SUCCESS_LOG);

        return SUCCESS_LOG;
    }

}
