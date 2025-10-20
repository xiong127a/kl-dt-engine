package com.zb.kl.busi.service.impl;

import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtmetadata.a2a.core.A2AChatRecordAble;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicInteger;
import com.zb.kl.kldtmetadata.types.basictypes.BasicJSON;
import com.zb.kl.kldtmetadata.types.basictypes.BasicJSONArray;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.DigitalEntityReserver;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.QueryConverter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @date 2025/9/20 17:12
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
public class A2AChatRecordImpl implements A2AChatRecordAble {

    @Resource
    private IgniteCacheAble igniteCacheAble;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void save(String sessionId, String content, String abilityCode, String entityCode, String userId, String question, int supplementFlag) {
        List<String> lineage = igniteCacheAble.getHashValue(Constant.ENTITY_BASE_INFO_PRE + entityCode, "lineage");
        if (!lineage.contains("CollaborativePlanningAgent")) {
            log.info("不是协同规划智能体，不记入历史记录");
            return;
        }

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propCode", new BasicString("PROP_SessionHistory"));

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("Attr_Id", UUID.randomUUID().toString());
            jsonObject.put("Attr_SessionId", sessionId);
            jsonObject.put("Attr_History", content);
            jsonObject.put("Attr_UserId", userId);
            jsonObject.put("Attr_EntityCode", entityCode);
            jsonObject.put("Attr_Question", question);
            jsonObject.put("Attr_SupplementFlag", supplementFlag);

            JSONArray jsonArray = new JSONArray();
            jsonArray.put(jsonObject);

            kvCollection.put("dataJson", new BasicJSONArray(jsonArray));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("setPropertyValues")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                digitalTwin.executeService("addDataTable", kvCollection);
            } catch (Exception e) {
                log.error("Method save error !", e);
            }
        }
    }

    @Override
    public List<Map<String, Object>> get(String sessionId, String abilityCode, String entityCode) {
        List<String> lineage = igniteCacheAble.getHashValue(Constant.ENTITY_BASE_INFO_PRE + entityCode, "lineage");
        if (!lineage.contains("CollaborativePlanningAgent")) {
            log.info("不是协同规划智能体，不记入历史记录");
            return new ArrayList<>();
        }

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("pageNumber", new BasicInteger(1));
            kvCollection.put("pageSize", new BasicInteger(10000));

            QueryConverter.Filter where = new QueryConverter.Filter();
            List<QueryConverter.Filter> filters = new ArrayList<>();
            where.setFilters(filters);
            where.setType("AND");
            QueryConverter.Filter entityCodeFilter = new QueryConverter.Filter();
            entityCodeFilter.setFieldName("Attr_EntityCode");
            entityCodeFilter.setValue(entityCode);
            entityCodeFilter.setType("EQ");
            filters.add(entityCodeFilter);
            QueryConverter.Filter sessionIdFilter = new QueryConverter.Filter();
            sessionIdFilter.setFieldName("Attr_SessionId");
            sessionIdFilter.setValue(sessionId);
            sessionIdFilter.setType("EQ");
            filters.add(sessionIdFilter);

            kvCollection.put("whereData", new BasicJSON(new JSONObject(JSON.toJSONString(where))));
            kvCollection.put("propCode", new BasicString("PROP_SessionHistory"));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("dataQueryList")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet dataSet = (DataSet) digitalTwin.executeService("dataQueryList", kvCollection);
                if (null == dataSet || dataSet.isEmpty()) {
                    return new ArrayList<>();
                }

                LinkedList list = (LinkedList) dataSet.getFirstRow().getValue("result");
                if (list.isEmpty()) {
                    return new ArrayList<>();
                }
                JSONObject jsonObject = (JSONObject) list.get(0);
                List<Map<String, Object>> result = new ArrayList<>();
                List<Map<String, Object>> mapList = (List<Map<String, Object>>) jsonObject.get("result");
                for (Object o : mapList) {
                    Map<String, Object> map = (Map<String, Object>) o;
                    String history = (String) map.get("ATTR_HISTORY");

                    result.add(objectMapper.readValue(history, new TypeReference<>() {
                    }));
                }
                return result;
            } catch (Exception e) {
                log.error("Method get error !", e);
            }

        }
        return new ArrayList<>();
    }

    @Override
    public boolean delete(String sessionId, String abilityCode, String entityCode) {
        List<String> lineage = igniteCacheAble.getHashValue(Constant.ENTITY_BASE_INFO_PRE + entityCode, "lineage");
        if (!lineage.contains("CollaborativePlanningAgent")) {
            log.info("不是协同规划智能体，不记入历史记录");
            return false;
        }

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propCode", new BasicString("PROP_SessionHistory"));
            kvCollection.put("field", new BasicString("Attr_SessionId"));
            kvCollection.put("value", new BasicString(sessionId));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("dataTableDelete")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet dataSet = (DataSet) digitalTwin.executeService("dataTableDelete", kvCollection);
                if (null == dataSet || dataSet.isEmpty()) {
                    return false;
                }

                return (Boolean) dataSet.getFirstRow().getValue("result");
            } catch (Exception e) {
                log.error("Method get error !", e);
            }

        }
        return false;
    }

    @Override
    public List<Map<String, Object>> list(String entityCode, String abilityCode, String userId, String sessionId) {
        List<String> lineage = igniteCacheAble.getHashValue(Constant.ENTITY_BASE_INFO_PRE + entityCode, "lineage");
        if (!lineage.contains("CollaborativePlanningAgent")) {
            log.info("不是协同规划智能体，不记入历史记录");
            return new ArrayList<>();
        }

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("pageNumber", new BasicInteger(1));
            kvCollection.put("pageSize", new BasicInteger(10000));

            QueryConverter.Filter where = new QueryConverter.Filter();
            List<QueryConverter.Filter> filters = new ArrayList<>();
            where.setFilters(filters);
            where.setType("AND");
            QueryConverter.Filter entityCodeFilter = new QueryConverter.Filter();
            entityCodeFilter.setFieldName("ATTR_ENTITYCODE");
            entityCodeFilter.setValue(entityCode);
            entityCodeFilter.setType("EQ");
            filters.add(entityCodeFilter);
            // 问题不为空
            QueryConverter.Filter questionFilter = new QueryConverter.Filter();
            questionFilter.setFieldName("ATTR_QUESTION");
            questionFilter.setValue("");
            questionFilter.setType("NE");
            filters.add(questionFilter);
            if (null != sessionId) {
                QueryConverter.Filter sessionIdFilter = new QueryConverter.Filter();
                sessionIdFilter.setFieldName("ATTR_SESSIONID");
                sessionIdFilter.setValue(sessionId);
                sessionIdFilter.setType("EQ");
                filters.add(sessionIdFilter);
            }

            kvCollection.put("whereData", new BasicJSON(new JSONObject(JSON.toJSONString(where))));
            kvCollection.put("propCode", new BasicString("PROP_SessionHistory"));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("dataQueryList")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet dataSet = (DataSet) digitalTwin.executeService("dataQueryList", kvCollection);
                if (null == dataSet || dataSet.isEmpty()) {
                    return new ArrayList<>();
                }

                LinkedList list = (LinkedList) dataSet.getFirstRow().getValue("result");
                if (list.isEmpty()) {
                    return new ArrayList<>();
                }
                JSONObject jsonObject = (JSONObject) list.get(0);
                List<Map<String, Object>> result = new ArrayList<>();
                List<Map<String, Object>> mapList = (List<Map<String, Object>>) jsonObject.get("result");
                Map<String, Object> tempMap;
                for (Object o : mapList) {
                    Map<String, Object> map = (Map<String, Object>) o;
                    tempMap = new HashMap<>();
                    tempMap.put("question", map.get("ATTR_QUESTION"));
                    tempMap.put("entityCode", entityCode);
                    tempMap.put("userId", userId);
                    tempMap.put("sessionId", map.get("ATTR_SESSIONID"));

                    result.add(tempMap);
                }
                return result;
            } catch (Exception e) {
                log.error("Method get error !", e);
            }

        }
        return new ArrayList<>();
    }
}
