package com.zb.kl.persistence;

import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtppp.tsdb.TSDBPersistence;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;

/**
 * @date 2024/8/23 15:16
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Repository
public class OpenTSDB implements TSDBPersistence {

    @Value("${persistence.openTSDB.url.put}")
    private String putUrl;

    @Value("${persistence.openTSDB.url.query}")
    private String queryUrl;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public boolean save(String entityCode, String entityPropCode, String aspectAttrCode, IBasicType propertyValue, long utcMillis) {
        String metric = String.format("%s#%s#%s", entityCode, entityCode, aspectAttrCode);
        PutBody putBody = PutBody.builder()
                .metric(metric)
                .timestamp(utcMillis)
                .value(propertyValue.getStringValue())
                .build();

        try {
            return null == HttpUtil.post(putUrl, objectMapper.writeValueAsString(putBody));
        } catch (JsonProcessingException e) {
            log.error("EntityCode [{}] entityPropCode [{}] aspectAttrCode [{}] propertyValue [{}] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, propertyValue, e);

            throw CommonException.error(String.format("EntityCode [%s] entityPropCode [%s] aspectAttrCode [%s] propertyValue [%s] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, propertyValue));
        }
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    static
    class PutBody {
        private String metric;

        private long timestamp;

        private String value;
    }
}
