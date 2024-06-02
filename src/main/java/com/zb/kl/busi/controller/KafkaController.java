package com.zb.kl.busi.controller;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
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
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @RequestMapping("/sendMsg/{topic}")
    @ResponseBody
    public String sendMsg(@PathVariable("topic") String topic, @RequestParam("content") String content) throws JsonProcessingException {
        List<Map<String, Object>> mapList = objectMapper.readValue(content, new TypeReference<>() {
        });

        kafkaTemplate.send(topic, objectMapper.writeValueAsString(mapList));

        log.info("send successful !");

        return "send successful !";
    }

    @RequestMapping("/sendMsg2/{topic}")
    @ResponseBody
    public String sendMsg2(@PathVariable("topic") String topic, @RequestBody List<Map<String, Object>> list) throws JsonProcessingException {
        kafkaTemplate.send(topic, objectMapper.writeValueAsString(list));

        log.info("send successful !");

        return "send successful !";
    }

    @RequestMapping("/sendMsg3")
    @ResponseBody
    public String sendMsg3(@RequestParam("topic") String topic, @RequestParam("radarData") String radarData) throws JsonProcessingException {
        if (StrUtil.isBlank(topic) || StrUtil.isBlank(radarData)) {
            log.error("Topic radarData cannot be blank !");

            return "Send failed !";
        }

        Map<String, Object> map = objectMapper.readValue(radarData, new TypeReference<>() {
        });

        kafkaTemplate.send(topic, objectMapper.writeValueAsString(map));

        log.info("send successful !");

        return "send successful !";
    }

//    @KafkaListener(topics = "ck-test",groupId = "ck11")
    public void receiveData(List<ConsumerRecord<?, ?>> consumerRecords) {

        for (ConsumerRecord<?, ?> record : consumerRecords) {
            System.out.println(record.value());
        }
    }
}
