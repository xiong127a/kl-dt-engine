package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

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
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @RequestMapping("/sendMsg/{topic}")
    @ResponseBody
    public String sendMsg(@PathVariable("topic") String topic, @RequestBody Map<String,Object> msg) throws JsonProcessingException {
        kafkaTemplate.send(topic, objectMapper.writeValueAsString(msg));

        log.info("send successful !");

        return "send successful !";
    }

}
