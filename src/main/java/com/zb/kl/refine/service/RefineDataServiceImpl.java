package com.zb.kl.refine.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @date 2025/4/10 14:51
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@RequiredArgsConstructor
@Service
@Slf4j
public class RefineDataServiceImpl implements RefineDataService {
    private final IgniteCacheAble igniteCacheAble;
    private final DigitalTwinEntityMapper digitalTwinEntityMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void fillLineagesPath() {
        Set<String> set = igniteCacheAble.getSet(Constant.DIGITAL_TWIN_CREATED_CODE);
        if (set.isEmpty()) {
            log.error("已创建孪生体code为空");
            return;
        }

        TwinEntityQuery entityQuery;
        StringBuilder builder;
        for (String twinCode : set) {
            entityQuery = new TwinEntityQuery();
            entityQuery.setTwinCode(twinCode);
            List<DigitalTwinEntity> entityList = digitalTwinEntityMapper.getDigitalTwinEntityList(entityQuery);
            if (null == entityList || entityList.isEmpty()) {
                log.info("查询到孪生体[code={}]的实体共计[{}]个", twinCode, 0);
                continue;
            }
            log.info("查询到孪生体[code={}]的实体共计[{}]个", twinCode, entityList.size());

            String fullTwinDefinition = igniteCacheAble.getString(twinCode);
            if (null == fullTwinDefinition) {
                log.warn("缓存中孪生体定义[code={}]是空的", twinCode);
                continue;
            }

            Map<String, Object> digitalTwinDefine;
            try {
                digitalTwinDefine = objectMapper.readValue(fullTwinDefinition, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                log.error("解析孪生体[code={}]定义失败", twinCode, e);
                continue;
            }

            TwinningDefinition twinningDefinition = objectMapper.convertValue(digitalTwinDefine.get("twin"), TwinningDefinition.class);
            List<String> lineages = twinningDefinition.getEntityReferences().getLineages();
            if (lineages.isEmpty()) {
                log.error("缓存中孪生体[code={}]血缘链为空", twinCode);
                continue;
            }
            builder = new StringBuilder();
            for (String lineage : lineages) {
                builder.append("/").append(lineage);
            }
            builder.append("/");

            for (DigitalTwinEntity digitalTwinEntity : entityList) {
                digitalTwinEntity.setUpdateTime(new Date());
                digitalTwinEntity.setLineagesPath(builder.toString());
                digitalTwinEntityMapper.update(digitalTwinEntity);
            }

            log.info("孪生体[code={}]实体的血缘链字段补充完成", twinCode);
        }
    }
}
