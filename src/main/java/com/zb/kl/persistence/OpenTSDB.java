package com.zb.kl.persistence;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.PropertyDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicLong;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtppp.entity.dto.TSDBQueryDto;
import com.zb.kl.kldtppp.entity.dto.TSDBSaveDto;
import com.zb.kl.kldtppp.tsdb.TSDBPersistence;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    public boolean save(TSDBSaveDto tsdbSaveDto) {
        String entityCode = tsdbSaveDto.getEntityCode();
        String entityPropCode = tsdbSaveDto.getEntityPropCode();
        String aspectAttrCode = tsdbSaveDto.getAspectAttrCode();
        Object propertyValue;
        try {
            propertyValue = DataType.convertToPrimitive(tsdbSaveDto.getPropertyValue().getValue(), tsdbSaveDto.getPropertyValue().getDataType()).getValue();
        } catch (Exception e) {
            log.error("Data[{}] convert to primitive error", tsdbSaveDto.getPropertyValue(), e);

            throw new RuntimeException(e);
        }

        String metric = String.format("%s#%s#%s", entityCode, entityPropCode, aspectAttrCode);
        PutBody putBody = PutBody.builder()
                .metric(metric)
                .timestamp(tsdbSaveDto.getMillis())
                .value(propertyValue)
                .tags(Tags.builder().abilityCode(tsdbSaveDto.getAbilityCode()).build())
                .build();

        String putBodyStr;
        try {
            putBodyStr = objectMapper.writeValueAsString(putBody);
        } catch (JsonProcessingException e) {
            log.error("EntityCode [{}] entityPropCode [{}] aspectAttrCode [{}] propertyValue [{}] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, propertyValue, e);

            throw CommonException.error(String.format("EntityCode [%s] entityPropCode [%s] aspectAttrCode [%s] propertyValue [%s] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, propertyValue));
        }

        String response = HttpUtil.post(putUrl, putBodyStr);

        if (StrUtil.isNotBlank(response)) {
            Map<String, Object> responseMap;
            try {
                responseMap = objectMapper.readValue(response, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }

            String error = "error";
            if (responseMap.containsKey(error)) {
                Map<String, String> errorMap = Convert.toMap(String.class, String.class, responseMap.get(error));

                String message = "message";
                if (errorMap.containsKey(message)) {
                    String errorMessage = errorMap.get(message);

                    log.error("Request openTSDB error. Error reason is [{}]", errorMessage);

                    throw CommonException.error(String.format("Request openTSDB error. Error reason is [%s]", errorMessage));
                }

            }
        }

        return true;
    }

    @Override
    public DataSet get(TSDBQueryDto tsdbQueryDto) {
        List<FieldDefinition> fieldDefinitions = Lists.newArrayList();
        fieldDefinitions.addAll(tsdbQueryDto.getPropertyDefinitions());
        fieldDefinitions.add(new FieldDefinition("timestamp", "timestamp", "timestamp", DataType.LONG));

        DataSet dataSet = new DataSet(new DataSchemaDefinition(fieldDefinitions));

        queryAndSetResult(tsdbQueryDto, dataSet);

        return dataSet;
    }

    private void queryAndSetResult(TSDBQueryDto tsdbQueryDto, DataSet dataSet) {
        //组织请求参数
        String entityCode = tsdbQueryDto.getEntityCode();
        String entityPropCode = tsdbQueryDto.getEntityPropCode();
        long start = tsdbQueryDto.getStart();
        long end = tsdbQueryDto.getEnd();
        List<QueryCondition> conditions = Lists.newArrayList();
        List<PropertyDefinition> aspectAttrDefinitions = tsdbQueryDto.getPropertyDefinitions();
        for (PropertyDefinition aspectAttrDefinition : aspectAttrDefinitions) {

            String aspectAttrCode = aspectAttrDefinition.getCode();

            QueryCondition queryCondition = QueryCondition.builder()
                    .metric(String.format("%s#%s#%s", entityCode, entityPropCode, aspectAttrCode))
                    .aggregator(tsdbQueryDto.getAggregator())
                    .build();
            if (null != tsdbQueryDto.getInterval() && null != tsdbQueryDto.getAggregate() && null != tsdbQueryDto.getFillPolicy()) {
                String downsample = String.format("%s-%s-%s", tsdbQueryDto.getInterval(), tsdbQueryDto.getAggregate(), tsdbQueryDto.getFillPolicy());

                queryCondition.setDownsample(downsample);
            }

            if (null != tsdbQueryDto.getType() && null != tsdbQueryDto.getTagk() && null != tsdbQueryDto.getFilter() && null != tsdbQueryDto.getGroupBy()) {
                List<Filter> filters = Lists.newArrayList(Filter.builder()
                        .type(tsdbQueryDto.getType())
                        .tagk(tsdbQueryDto.getTagk())
                        .filter(tsdbQueryDto.getFilter())
                        .groupBy(tsdbQueryDto.getGroupBy())
                        .build());

                queryCondition.setFilters(filters);
            }

            conditions.add(queryCondition);
        }

        Map<String, PropertyDefinition> propertyDefinitionMap = aspectAttrDefinitions.stream().collect(Collectors.toMap(PropertyDefinition::getCode, p -> p));
        QueryBody queryBody = QueryBody.builder()
                .start(start)
                .end(end)
                .showTSUIDs(true)
                .msResolution(tsdbQueryDto.isMsResolution())
                .queries(conditions).build();

        //发送请求
        String responseStr;
        try {
            responseStr = HttpUtil.post(queryUrl, objectMapper.writeValueAsString(queryBody));
        } catch (JsonProcessingException e) {
            log.error("QueryBody serialize error. EntityCode [{}] entityPropCode [{}] serialize error",
                    entityCode, entityPropCode, e);

            throw CommonException.error(String.format("QueryBody serialize error. EntityCode [%s] entityPropCode [%s] serialize error",
                    entityCode, entityPropCode));
        }

        //处理请求结果
        if (StrUtil.isNotBlank(responseStr)) {
            List<Map<String, Object>> responseList;
            try {
                responseList = objectMapper.readValue(responseStr, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {

                String error = "error";
                if (responseStr.contains(error)) {
                    try {
                        Map<String, Object> errorMap = objectMapper.readValue(responseStr, new TypeReference<>() {
                        });

                        Object errorMsg = Convert.toMap(String.class, Object.class, errorMap.get(error)).get("message");

                        log.error("Query openTSDB error. [errorMessage={}]", errorMsg);

                        throw CommonException.error(String.format("Query openTSDB error. [errorMessage=%s]", errorMsg));
                    } catch (JsonProcessingException ex) {
                        log.error("Error response deserialize error", e);

                        throw CommonException.error("Error response deserialize error", e);
                    }
                }

                log.error("Response deserialize error", e);

                throw CommonException.error("Response deserialize error", e);
            }

            if (CollUtil.isNotEmpty(responseList)) {
                /*
                 * responseList
                 *
                 * eg :
                 *    [
                 *     {
                 *         "metric": "Thor#super_power#id",
                 *         "tags": {
                 *             "abilityCode": "14396105435168"
                 *         },
                 *         "aggregateTags": [],
                 *         "dps": {
                 *             "1724668612": "10",
                 *             "1724668612": "11"
                 *         }
                 *     },
                 *     {
                 *         "metric": "Thor#super_power#name",
                 *         "tags": {
                 *             "abilityCode": "14396105435168"
                 *         },
                 *         "aggregateTags": [],
                 *         "dps": {
                 *             "1724668612": "ding",
                 *             "1724668612": "yang"
                 *         }
                 *     }
                 *   ]
                 */
                List<Map<String, Map<String, Object>>> dpsCodeValues = Lists.newArrayList();
                for (Map<String, Object> map : responseList) {

                    Object dpsObj = map.get("dps");
                    if (null != dpsObj) {
                        Map<String, Object> dpsMap = objectMapper.convertValue(dpsObj, new TypeReference<>() {
                        });

                        String metric = Convert.toStr(map.get("metric"));
                        String aspectAttrCode = metric.split("#")[2];

                        Map<String, Map<String, Object>> dpsCodeValueMap = Maps.newHashMap();
                        for (Map.Entry<String, Object> dpsEntry : dpsMap.entrySet()) {
                            Map<String, Object> codeValueMap = Maps.newHashMap();

                            codeValueMap.put(aspectAttrCode, dpsEntry.getValue());
                            dpsCodeValueMap.put(dpsEntry.getKey(), codeValueMap);
                        }

                        dpsCodeValues.add(dpsCodeValueMap);
                    }
                }

                /*
                 * before processing:
                 *
                 * dpsCodeValues
                 * eg:
                 * [
                 *    {
                 * 		"1724668612": {
                 * 			"name": "andy"
                 *        }
                 *    },
                 *    {
                 * 		"1724668612": {
                 * 			"id": "1"
                 *        }
                 *    }
                 * ]
                 */
                //适用同一个实体不同字段结果集处理，按照时间戳合并字段值
                Map<String, Map<String, Object>> timestampMap = Maps.newHashMap();
                for (Map<String, Map<String, Object>> dpsCodeValue : dpsCodeValues) {

                    for (Map.Entry<String, Map<String, Object>> timestampValueEntry : dpsCodeValue.entrySet()) {

                        String timestamp = timestampValueEntry.getKey();
                        Map<String, Object> value = timestampValueEntry.getValue();

                        if (timestampMap.containsKey(timestamp)) {
                            Map<String, Object> originTimeMap = timestampMap.get(timestamp);
                            originTimeMap.putAll(value);

                            continue;
                        }

                        timestampMap.put(timestamp, value);
                    }

                }
                /*
                 * after processing:
                 *
                 * {
                 * 	"1724668612": {
                 * 		"name": "andy",
                 * 		"id": "1"
                 * 	    }
                 * }
                 */

                KVCollectionList kvCollections = new KVCollectionList();
                KVCollection kvCollection;
                for (Map.Entry<String, Map<String, Object>> timestampEntry : timestampMap.entrySet()) {

                    kvCollection = new KVCollection();

                    kvCollection.put("timestamp", new BasicLong(Long.parseLong(timestampEntry.getKey())));

                    for (Map.Entry<String, Object> codeValueEntry : timestampEntry.getValue().entrySet()) {

                        String aspectAttrCode = codeValueEntry.getKey();
                        PropertyDefinition aspectAttrDefinition = propertyDefinitionMap.get(aspectAttrCode);
                        Object value = codeValueEntry.getValue();

                        IBasicType iBasicType;
                        try {
                            iBasicType = DataType.convertToPrimitive(value, aspectAttrDefinition.getDataType());
                        } catch (Exception e) {
                            log.error("Value [{}] convertToPrimitive primitive type [{}] error.", aspectAttrCode, aspectAttrDefinition.getDataType(), e);

                            throw CommonException.error(String.format("Value [%s] convertToPrimitive primitive type [%s] error.",
                                    aspectAttrCode, aspectAttrDefinition.getDataType()));
                        }

                        kvCollection.put(codeValueEntry.getKey(), iBasicType);
                    }

                    kvCollections.add(kvCollection);
                }

                dataSet.setData(kvCollections);
            }
        }
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Data
    static class PutBody {
        private String metric;

        private long timestamp;

        private Object value;

        private Tags tags;
    }


    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Data
    static class QueryBody {
        private long start;

        private long end;

        private boolean msResolution;

        private boolean showTSUIDs;

        private List<QueryCondition> queries;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Data
    static class QueryCondition {
        private String metric;

        /**
         * 计算函数 <avg|max|min|mult|sum|count|dev|median|ret|exp:(a+b+c)/3.0>，默认ret(数据原值数组)
         */
        private String aggregator;

        /**
         * downsample字段是一个字符串，该字段由 interval-aggregate-fill policy 组成，分别表示时间间隔、聚合方法、缺少的值补齐的方法
         * 2s-min-zero - 下采样间隔为2s，聚合方法是取聚合区间的最小值，并且缺少的值用0补齐：
         */
        private String downsample;

        private List<Filter> filters;

        /**
         * 查询时不使用tags条件
         */
        private Tags tags;
    }

    @Builder
    @Data
    static class Tags {
        private String abilityCode;
    }

    /**
     *  eg:
     *  {
     *     "type":"literal_or",
     *     "tagk":"host",
     *    "filter":"web01|web02",
     *    "groupBy":true
     *   }
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    static class Filter {
        /**
         * 过滤器的类型，可以访问 /api/config/filters 接口查看支持的所有类型，这里 literal_or 表示value是一个枚举
         */
        private String type;

        /**
         * 指定过滤的key
         */
        private String tagk;

        /**
         * 和type相对应，这里表示对web01和web02都进行匹配
         */
        private String filter;

        /**
         * 是否对匹配到的数据进行分组
         */
        private Boolean groupBy;
    }
}
