package com.zb.kl.util;


import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

import jakarta.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * @date 2024/2/1 15:27
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Deprecated
@Slf4j
@Component
public class DigitalTwinJsonUtil {
    @Resource
    private MinioAble minioComponent;

    @Resource
    private ObjectMapper objectMapper;

    @Value("${minio.bucketName}")
    private String bucketName;

    @SneakyThrows
    public boolean uploadDigitalTwinDefine(String twinCode, String twinDefine) {
        if (StrUtil.isBlank(twinCode) || StrUtil.isBlank(twinDefine)) {
            log.error("Upload twinCode or TwinDefine Lack !");

            return false;
        }

        minioComponent.putObject(bucketName, twinCode, new ByteArrayInputStream(twinDefine.getBytes(StandardCharsets.UTF_8)), MimeTypeUtils.APPLICATION_JSON_VALUE);

        return true;
    }

    public Map<String, Object> getDigitalTwinDefine(String twinId) {
        InputStream inputStream = minioComponent.getObject(bucketName, twinId);

        String str = new String(IoUtil.readBytes(inputStream));

        try {
            return objectMapper.readValue(str, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            log.error("Pares json error !", e);

            return Maps.newHashMap();
        }
    }

}
