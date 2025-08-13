package com.zb.kl.persistence;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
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
import com.zb.kl.kldtmetadata.types.basictypes.BasicDataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicLong;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.tsdb.TSDBPersistence;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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

    @Value("${persistence.openTSDB.url.put}?details")
    private String putUrl;

    @Value("${persistence.openTSDB.url.query}")
    private String queryUrl;

    @Value("${persistence.openTSDB.url.day:30}")
    private Integer day;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public boolean save(TSDBSaveDto<?, ?> tsdbSaveDto) {
        String entityCode = tsdbSaveDto.getEntityCode();
        String entityPropCode = tsdbSaveDto.getEntityPropCode();
        String aspectAttrCode = tsdbSaveDto.getAspectAttrCode();
        String stringValue = tsdbSaveDto.getPropertyValue().getStringValue();
        if (stringValue == null || stringValue.isEmpty()) {
            log.warn("Entity[entityCode={}] attribute[entityPropCode={}aspectAttrCode={}] values are not saved if they are empty.",
                    entityCode, entityPropCode, aspectAttrCode
            );

            return false;
        }


        String metric = String.format("%s#%s#%s", entityCode, entityPropCode, aspectAttrCode);
        PutBody putBody = PutBody.builder()
                .metric(metric)
                .timestamp(tsdbSaveDto.getMillis())
                .value(stringValue)
                .tags(Tags.builder().abilityCode(tsdbSaveDto.getAbilityCode()).build())
                .build();

        String putBodyStr;
        try {
            putBodyStr = objectMapper.writeValueAsString(putBody);
        } catch (JsonProcessingException e) {
            log.error("EntityCode [{}] entityPropCode [{}] aspectAttrCode [{}] propertyValue [{}] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, stringValue, e);

            throw CommonException.error(String.format("EntityCode [%s] entityPropCode [%s] aspectAttrCode [%s] propertyValue [%s] serialize error",
                    entityCode, entityPropCode, aspectAttrCode, stringValue));
        }

        log.info("The url to request opentsdb is[url={}] the content is[content={}].", putUrl, putBodyStr);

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
                log.error("Request openTSDB error[detailsMsg={}].", responseMap.get(error));

                Map<String, String> errorMap = Convert.toMap(String.class, String.class, responseMap.get(error));

                String message = "message";
                if (errorMap.containsKey(message)) {
                    String errorMessage = errorMap.get(message);

                    log.error("Request openTSDB error[msg={}]", errorMessage);

                    throw CommonException.error("Request openTSDB error");
                }

            }
        }

        return true;
    }

    @Override
    public DataSet get(TSDBSingleAspectQueryDto tsdbSingleAspectQueryDto) {
        List<FieldDefinition> fieldDefinitions = Lists.newArrayList();
        fieldDefinitions.addAll(tsdbSingleAspectQueryDto.getPropertyDefinitions());
        fieldDefinitions.add(new FieldDefinition("timestamp", "timestamp", "timestamp", DataType.LONG));

        DataSet dataSet = new DataSet(new DataSchemaDefinition(fieldDefinitions));

        Map<String, Map<String, Object>> timestampMap = query(tsdbSingleAspectQueryDto);

        if (null != timestampMap) {
            //将查询结果按照倒叙排列
            ArrayList<Map.Entry<String, Map<String, Object>>> entries = new ArrayList<>(timestampMap.entrySet());
            entries.sort((o1, o2) -> o2.getKey().compareTo(o1.getKey()));

            KVCollectionList kvCollections = new KVCollectionList();
            KVCollection kvCollection;
            for (Map.Entry<String, Map<String, Object>> timestampEntry : entries) {

                kvCollection = new KVCollection();

                kvCollection.put("timestamp", new BasicLong(Long.parseLong(timestampEntry.getKey())));

                Map<String, PropertyDefinition> propertyDefinitionMap = tsdbSingleAspectQueryDto.getPropertyDefinitions().stream().collect(Collectors.toMap(PropertyDefinition::getCode, p -> p));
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

        return dataSet;
    }

    @Override
    public DataSet get(TSDBMultiAspectQueryDto tsdbMultiAspectQueryDto) {
        Map<String, Map<String, PropertyDefinition>> propCodesAapectFieldsMap = tsdbMultiAspectQueryDto.getPropCodesAapectFieldsMap();

        Map<String, Map<String, Map<String, Object>>> propCodeTimestampMap = Maps.newHashMap();
        List<FieldDefinition> fieldDefinitions = Lists.newArrayList();
        fieldDefinitions.add(new FieldDefinition("timestamp", "timestamp", "timestamp", DataType.LONG));
        for (Map.Entry<String, Map<String, PropertyDefinition>> propCodesAapectFieldsEntry : propCodesAapectFieldsMap.entrySet()) {

            String propCode = propCodesAapectFieldsEntry.getKey();
            fieldDefinitions.add(new FieldDefinition(propCode, propCode, "AspectModel description", DataType.DATASET));

            Map<String, PropertyDefinition> aspectFieldsDefinitionMap = propCodesAapectFieldsEntry.getValue();

            TSDBSingleAspectQueryDto tsdbSingleAspectQueryDto = BeanUtil.copyProperties(tsdbMultiAspectQueryDto, TSDBSingleAspectQueryDto.class);
            tsdbSingleAspectQueryDto.setTwinPropCode(propCode);
            tsdbSingleAspectQueryDto.setPropertyDefinitions(aspectFieldsDefinitionMap.values().stream().toList());

            Map<String, Map<String, Object>> timestampMap = query(tsdbSingleAspectQueryDto);

            if (null != timestampMap) {

                /*
                 * {
                 * 	"super_power": {
                 * 		"1724668612": {
                 * 			"name": "andy",
                 * 			"id": "1"
                 * 		        } },
                 * 	"king_power": {
                 * 		"1724668612": {
                 * 			"name": "andy",
                 * 			"id": "1"
                 * 		}
                 * 	}
                 * }
                 */
                propCodeTimestampMap.put(propCode, timestampMap);
            }
        }

        DataSet dataSet = new DataSet(new DataSchemaDefinition(fieldDefinitions));

        Map<String, Map<String, Map<String, Object>>> timestampMap = Maps.newHashMap();

        for (Map.Entry<String, Map<String, Map<String, Object>>> propCodeTimestampEntry : propCodeTimestampMap.entrySet()) {

            /* super_power */
            String propCode = propCodeTimestampEntry.getKey();
            /* {"1724668612":{"name":"andy","id":"1"}} */
            Map<String, Map<String, Object>> timestampDataMap = propCodeTimestampEntry.getValue();
            for (Map.Entry<String, Map<String, Object>> timestampDataEntry : timestampDataMap.entrySet()) {

                /* 1724668612 */
                String timestamp = timestampDataEntry.getKey();
                /* {"name":"andy","id":"1"} */
                Map<String, Object> dataMap = timestampDataEntry.getValue();

                Map<String, Map<String, Object>> propCodeDataMap;
                if (timestampMap.containsKey(timestamp)) {
                    /* {"super_power":{"name":"andy","id":"1"}} */
                    propCodeDataMap = timestampMap.get(timestamp);

                    propCodeDataMap.put(propCode, dataMap);
                    continue;
                }

                propCodeDataMap = Maps.newHashMap();
                propCodeDataMap.put(propCode, dataMap);

                /*
                 * {
                 * 	"1724668612": {
                 * 		"super_power": {
                 * 			"name": "andy",
                 * 			"id": "1"
                 * 		        },
                 * 		"king_power": {
                 * 			"name": "andy",
                 * 			"id": "1"
                 *        }   	}
                 * }
                 */
                timestampMap.put(timestamp, propCodeDataMap);
            }
        }

        KVCollectionList kvCollections = new KVCollectionList();
        for (Map.Entry<String, Map<String, Map<String, Object>>> timestampEntry : timestampMap.entrySet()) {
            /* 1724668612 */
            String timestamp = timestampEntry.getKey();
            /* {"super_power":{"name":"andy","id":"1"}} */
            Map<String, Map<String, Object>> propCodeDataMap = timestampEntry.getValue();

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("timestamp", new BasicLong(Long.parseLong(timestamp)));

            for (Map.Entry<String, Map<String, Object>> propCodeDataEntry : propCodeDataMap.entrySet()) {

                /* super_power */
                String propCode = propCodeDataEntry.getKey();
                /* {"name":"andy","id":"1"} */
                Map<String, Object> dataMap = propCodeDataEntry.getValue();

                /* 构建最后结果集data中 super_power 的 schema和data数据 */
                DataSet propCodeDataSet = new DataSet();
                KVCollection propCodeData = new KVCollection();
                Map<String, PropertyDefinition> aspectFieldsDefinitionMap = tsdbMultiAspectQueryDto.getPropCodesAapectFieldsMap().get(propCode);
                /* 构建最后结果集data中 super_power 的 schema */
                propCodeDataSet.setSchema(new DataSchemaDefinition(Lists.newArrayList(aspectFieldsDefinitionMap.values().stream().toList())));

                for (Map.Entry<String, Object> dataEntry : dataMap.entrySet()) {
                    String aspectFieldsCode = dataEntry.getKey();
                    Object dataValue = dataEntry.getValue();

                    IBasicType basicType;
                    try {
                        String dataType = aspectFieldsDefinitionMap.get(aspectFieldsCode).getDataType();
                        basicType = DataType.convertToPrimitive(dataValue, dataType);
                    } catch (Exception e) {
                        log.error("DataValue[dataValue={}] convert to iBasicType[basicType={}] error", dataValue, dataEntry, e);

                        throw CommonException.error(String.format("DataValue[DataValue=%s] convert to iBasicType[BasicType=%s] error[Reason=%s]", dataValue, dataEntry, e.getMessage()));
                    }

                    /* 构建最后结果集data中 super_power 的 data数据 */
                    propCodeData.put(aspectFieldsCode, basicType);
                }
                /* 构建最后结果集data中的 super_power，将kvCollection添加到dataSet中 */
                propCodeDataSet.addRow(propCodeData);

                /* 将super_power添加到最终结果集的data中 */
                kvCollection.put(propCode, new BasicDataSet(propCodeDataSet));
            }

            /* 最终结果集data是一个数组 */
            kvCollections.add(kvCollection);
        }

        dataSet.setData(kvCollections);

        return dataSet;
    }

    /**
     *
     * @param tsdbSingleAspectQueryDto
     * @return
     *          eg:
     *            {
     *               "1724668612":
     *                          {
     *                          "name": "andy",
     *                           "id": "1"
     *                          }
     *             }
     */
    private Map<String, Map<String, Object>> query(TSDBSingleAspectQueryDto tsdbSingleAspectQueryDto) {
        //组织请求参数
        String entityCode = tsdbSingleAspectQueryDto.getEntityCode();
        String twinPropCode = tsdbSingleAspectQueryDto.getTwinPropCode();
        long start = tsdbSingleAspectQueryDto.getStart();
        long end = tsdbSingleAspectQueryDto.getEnd();
        List<QueryCondition> conditions = Lists.newArrayList();
        List<PropertyDefinition> aspectAttrDefinitions = tsdbSingleAspectQueryDto.getPropertyDefinitions();
        for (PropertyDefinition aspectAttrDefinition : aspectAttrDefinitions) {

            String aspectAttrCode = aspectAttrDefinition.getCode();

            QueryCondition queryCondition = QueryCondition.builder()
                    .metric(String.format("%s#%s#%s", entityCode, twinPropCode, aspectAttrCode))
                    .aggregator(tsdbSingleAspectQueryDto.getAggregator())
                    .build();
            if (null != tsdbSingleAspectQueryDto.getInterval() && null != tsdbSingleAspectQueryDto.getAggregate() && null != tsdbSingleAspectQueryDto.getFillPolicy()) {
                String downsample = String.format("%s-%s-%s", tsdbSingleAspectQueryDto.getInterval(), tsdbSingleAspectQueryDto.getAggregate(), tsdbSingleAspectQueryDto.getFillPolicy());

                queryCondition.setDownsample(downsample);
            }

            if (null != tsdbSingleAspectQueryDto.getType() && null != tsdbSingleAspectQueryDto.getTagk() && null != tsdbSingleAspectQueryDto.getFilter() && null != tsdbSingleAspectQueryDto.getGroupBy()) {
                List<Filter> filters = Lists.newArrayList(Filter.builder()
                        .type(tsdbSingleAspectQueryDto.getType())
                        .tagk(tsdbSingleAspectQueryDto.getTagk())
                        .filter(tsdbSingleAspectQueryDto.getFilter())
                        .groupBy(tsdbSingleAspectQueryDto.getGroupBy())
                        .build());

                queryCondition.setFilters(filters);
            }

            conditions.add(queryCondition);
        }

        QueryBody queryBody = QueryBody.builder()
                .start(start)
                .end(end)
                .showTSUIDs(true)
                .msResolution(tsdbSingleAspectQueryDto.isMsResolution())
                .queries(conditions).build();

        //发送请求
        String responseStr;
        try {
            String requestBodyStr = objectMapper.writeValueAsString(queryBody);

            log.info("The url to request opentsdb is[url={}] the content is[content={}].", queryUrl, requestBodyStr);

            responseStr = HttpUtil.post(queryUrl, requestBodyStr);
        } catch (JsonProcessingException e) {
            log.error("QueryBody serialize error. EntityCode [{}] entityPropCode [{}] serialize error",
                    entityCode, twinPropCode, e);

            throw CommonException.error(String.format("QueryBody serialize error. EntityCode [%s] entityPropCode [%s] serialize error",
                    entityCode, twinPropCode));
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

                return timestampMap;
            }
        }

        return null;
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
    static class QueryLastBody {
        //private boolean showTSUIDs;
        private List<QueryCondition> queries;
        private boolean resolveNames; // 新增字段，用于解析名称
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
        private String entityCode;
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

    /**
     * 保存LLM会话历史
     * {
     * "metric": "llmChatHistory_12", // 会话唯一标志:llmChatHistory_【sessionid】
     * "timestamp": 1346846405,
     * "value": "你好，算一下今天的运势"
     * }
     *
     * @param tsdbLlmSaveDto
     * @return
     */
    @Override
    public boolean saveLlmChatHistory(TSDBLlmSaveDto tsdbLlmSaveDto) {
        // 实现保存逻辑
        String metric = tsdbLlmSaveDto.getSessionId();
        long timestamp = System.currentTimeMillis() / 1000L; // 当前时间戳
        String value = tsdbLlmSaveDto.getContent();

        List<QueryCondition> conditions = Lists.newArrayList();
        QueryCondition queryCondition = QueryCondition.builder()
                .metric(metric)
                .build();
        conditions.add(queryCondition);

        PutBody putBody = PutBody.builder()
                .metric(metric)
                .tags(Tags.builder().abilityCode(tsdbLlmSaveDto.getAbilityCode()).build())
                .timestamp(timestamp)
                .value(value)
                .build();
        if (StrUtil.isNotEmpty(tsdbLlmSaveDto.getAbilityCode())) {
            putBody.setTags(Tags.builder().abilityCode(tsdbLlmSaveDto.getAbilityCode()).build());
        }

        String putBodyStr;
        try {
            putBodyStr = objectMapper.writeValueAsString(putBody);
        } catch (JsonProcessingException e) {
            throw CommonException.error("saveLlmChatHistory error,e={}", e);
        }

        log.info("The url to request opentsdb is[url={}] the content is[content={}].", putUrl, putBodyStr);

        String response = HttpUtil.post(putUrl, putBodyStr);
        if (StrUtil.isNotBlank(response)) {
            Map<String, Object> responseMap;
            try {
                responseMap = objectMapper.readValue(response, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
            if (1 != Convert.toInt(responseMap.get("success"))) {
                ArrayList<LinkedHashMap<String, Object>> errorList = (ArrayList<LinkedHashMap<String, Object>>) responseMap.get("errors");
                log.error("Request openTSDB error[detailsMsg={}].", errorList);
                if (errorList != null && !errorList.isEmpty()) {
                    for (LinkedHashMap<String, Object> errorMap : errorList) {
                        log.error("Request openTSDB datapoint={}, error={}", errorMap.get("datapoint"), errorMap.get("error"));
                        throw CommonException.error("Request openTSDB error");
                    }
                }
            }
        }
        return true;
    }

    /**
     * 通过sessionid查询大模型会话历史数据
     *
     * @param sessionid
     * @return
     */
    @Override
    public List<Map<String, Object>> getLlmChatHistory(String sessionid) {
        // 实现查询逻辑
        String metric = "llmChatHistory_refactor_" + sessionid;

        List<QueryCondition> conditions = Lists.newArrayList();
        QueryCondition queryCondition = QueryCondition.builder()
                .metric(metric)
                .build();
        conditions.add(queryCondition);

        // 获取当前时间的秒
        long end = System.currentTimeMillis() / 1000L;
        // 计算三十天前的时间的秒
        long start = end - day * 24 * 60 * 60;
        QueryBody queryBody = QueryBody.builder()
                .start(start)
                .end(end)
                .showTSUIDs(true)
                .msResolution(false)
                .queries(conditions).build();

        //发送请求
        String responseStr = "";
        try {
            String requestBodyStr = objectMapper.writeValueAsString(queryBody);

            log.info("The url to request opentsdb is[url={}] the content is[content={}].", queryUrl, requestBodyStr);
            responseStr = HttpUtil.post(queryUrl, requestBodyStr);
        } catch (JsonProcessingException e) {
            log.error("从opentsdb中获取数据失败", e);
        }

        //处理请求结果
        List<Map<String, Object>> responseList = new ArrayList<>();
        if (StrUtil.isNotBlank(responseStr)) {
            try {
                responseList = objectMapper.readValue(responseStr, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }
        return responseList;
    }

    /**
     * 保存功能树
     *
     * @param functionTreeDto
     * @return
     */
    @Override
    public boolean saveFunctionTree(FunctionTreeDto functionTreeDto) {
        String entityCode = functionTreeDto.getEntityCode();
        String logResult = functionTreeDto.getLogResult();
        String treeJson = functionTreeDto.getTreeJson();
        if (entityCode == null) {
            log.warn("Entity[entityCode={}] can't be empty.",
                    entityCode
            );
            return false;
        }

        String metric = String.format("functionTree#%s", entityCode);
        String stringValue = JSON.toJSONString(functionTreeDto);
        PutBody putBody = PutBody.builder()
                .metric(metric)
                .timestamp(functionTreeDto.getMillis())
                .value(stringValue)
                .tags(Tags.builder().entityCode(entityCode).build())
                .build();

        String putBodyStr;
        try {
            putBodyStr = objectMapper.writeValueAsString(putBody);
        } catch (JsonProcessingException e) {
            log.error("entityCode [{}] stringValue [{}] serialize error",
                    entityCode, stringValue, e);

            throw CommonException.error(String.format("entityCode [%s] stringValue [{}] serialize error",
                    entityCode, stringValue));
        }

        log.info("The url to request opentsdb is[url={}] the content is[content={}].", putUrl, putBodyStr);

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
                log.error("Request openTSDB error[detailsMsg={}].", responseMap.get(error));

                Map<String, String> errorMap = Convert.toMap(String.class, String.class, responseMap.get(error));

                String message = "message";
                if (errorMap.containsKey(message)) {
                    String errorMessage = errorMap.get(message);

                    log.error("Request openTSDB error[msg={}]", errorMessage);

                    throw CommonException.error("Request openTSDB error");
                }

            }
        }

        return true;
    }

    /**
     * 通过实体code查询功能树
     *
     * @param entityCode
     * @return
     */
    @Override
    public FunctionTreeDto getFunctionTree(String entityCode) {
        String metric = String.format("functionTree#%s", entityCode);

        //查询所有时间段内的数据
        List<QueryCondition> conditions = Lists.newArrayList();
        QueryCondition queryCondition = QueryCondition.builder()
                .metric(metric)
                .build();
        conditions.add(queryCondition);

        // 获取当前时间的秒
        long end = System.currentTimeMillis() / 1000L;
        // 开始时间设置为2025-01-01 00:00:00
        long start = 1735675200L;
        QueryBody queryBody = QueryBody.builder()
                .start(start)
                .end(end)
                .showTSUIDs(true)
                .msResolution(false)
                .queries(conditions).build();

        // 发送请求
        String responseStr = "";
        try {
            String requestBodyStr = objectMapper.writeValueAsString(queryBody);

            log.info("The url to request opentsdb is[url={}] the content is[content={}].", queryUrl, requestBodyStr);
            responseStr = HttpUtil.post(queryUrl, requestBodyStr);
        } catch (JsonProcessingException e) {
            log.error("从opentsdb中获取数据失败", e);
        }

        // 处理请求结果
        List<Map<String, Object>> responseList = new ArrayList<>();
        if (StrUtil.isNotBlank(responseStr)) {
            try {
                responseList = objectMapper.readValue(responseStr, new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }

        if (CollUtil.isNotEmpty(responseList)) {
            // 取排序后列表的第一条数据，即时间戳最大的数据
            Map<String, Object> latestData = responseList.get(0);
            Map<String, Object> dps = (Map<String, Object>) latestData.get("dps");

            // 修改：对 dps 按时间戳倒序排序，取第一条数据
            String latestTimestamp = dps.entrySet().stream()
                    .max(Map.Entry.comparingByKey())
                    .map(Map.Entry::getKey)
                    .orElse(null);

            if (latestTimestamp != null) {
                Object latestValue = dps.get(latestTimestamp);

                FunctionTreeDto functionTreeDto = JSON.parseObject(latestValue.toString(), FunctionTreeDto.class);

                return functionTreeDto;
            }
        }

        return null;
    }

}
