package com.zb.kl.busi.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtmetadata.a2a.core.SubTaskRecordAble;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicJSONArray;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.DigitalEntityReserver;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @date 2025/9/29 9:56
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
public class SubTaskRecordImpl implements SubTaskRecordAble {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Boolean save(String taskId, JSONArray subTasks, String abilityCode, String entityCode) {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propCode", new BasicString("PROP_SubTaskState"));
            kvCollection.put("dataJson", new BasicJSONArray(subTasks));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("addDataTable")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet dataSet = (DataSet) digitalTwin.executeService("addDataTable", kvCollection);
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
    public List<Map<String, Object>> list(String taskId, String abilityCode, String entityCode) {
        List<Map<String, Object>> result = new ArrayList<>();
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity("CollaborativePlanningAgent");
        if (null != digitalTwin) {

            KVCollection kvCollection = new KVCollection();
            kvCollection.put("propCode", new BasicString("PROP_SubTaskState"));
            kvCollection.put("field", new BasicString("ATTR_TASKID"));
            kvCollection.put("value", new BasicString(taskId));

            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode("CollaborativePlanningAgent")
                    .serviceCode("dataDetailsByKeyValue")
                    .abilityCode(abilityCode)
                    .entityCode(entityCode)
                    .build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet dataSet = (DataSet) digitalTwin.executeService("dataDetailsByKeyValue", kvCollection);
                if (null == dataSet || dataSet.isEmpty()) {
                    return result;
                }

                JSONObject jsonObjectResult = (JSONObject) dataSet.getFirstRow().getValue("result");
                String subTaskStates = jsonObjectResult.getString("ATTR_SUBTASKSTATES");
                if (null == subTaskStates || subTaskStates.isEmpty()) {
                    return result;
                }
                return objectMapper.readValue(subTaskStates, new TypeReference<>() {
                });
            } catch (Exception e) {
                log.error("Method get error !", e);
            }
        }
        return result;
    }
}
