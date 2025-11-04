package com.zb.kl.test.knowledgeGraph;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * 实体和关系测试
 */
@Slf4j
public class EntityAndRelationTest {

    private static final String BASE_URL = "http://192.168.6.34:8000/kl-dt-gateway";

    // 添加实体接口URL
    private static final String ADD_ENTITY_URL = BASE_URL + "/gateway/resource/DigitalTwinEntityService/service/addOrganizationEntity";
    
    // 添加实体关系接口URL
    private static final String ADD_RELATION_URL = BASE_URL + "/instanceTwin/insertKnowledgeGraphEdgeData";
    
    // 删除实体接口URL
    private static final String DELETE_ENTITY_URL = BASE_URL + "/instanceTwin/deleteEntityByCode";
    
    // 实体数量参数
    private static final int ENTITY_COUNT = 100;
    
    // 关系数量参数（实体数量的一半）
    private static final int RELATION_COUNT = ENTITY_COUNT / 2;

    /**
     * 测试添加实体和实体关系
     * 1. 循环ENTITY_COUNT次调用添加实体接口，entityCode从ENTITY_yjh1到ENTITY_yjh[ENTITY_COUNT]，entityName从yjh1到yjh[ENTITY_COUNT]
     * 2. 调用完后，再调用添加实体关系接口，将实体按头和尾进行关联
     */
    @Test
    public void testAddEntitiesAndRelations() {
        // 1. 循环添加ENTITY_COUNT个实体
        List<String> entityCodes = new ArrayList<>();
        for (int i = 1; i <= ENTITY_COUNT; i++) {
            String entityCode = "ENTITY_yjh_1103_" + i;
            String entityName = "yjh" + i;
            entityCodes.add(entityCode);
            
            // 构造请求参数
            JSONObject requestBody = new JSONObject();
            requestBody.put("abilityCode", "18786531571872");
            requestBody.put("entityName", entityName);
            requestBody.put("entityCode", entityCode);
            requestBody.put("entityType", 2);
            requestBody.put("description", "");
            requestBody.put("twinCode", "DT_yjh");
            requestBody.put("twinName", "yjh测试本体");
            requestBody.put("organizationId", "8372b322-a542-4419-8cdb-1d42e7077d91");
            
            // 发送POST请求
            try (HttpResponse response = HttpRequest.post(ADD_ENTITY_URL)
                    .body(requestBody.toJSONString())
                    .execute()) {
                if (response.isOk()) {
                    log.info("实体添加成功: {} - {}", entityCode, entityName);
                } else {
                    log.error("实体添加失败: {} - {}, 响应码: {}", entityCode, entityName, response.getStatus());
                }
            }
        }
        
        // 2. 添加实体关系，将实体按头尾对应进行关联
        for (int i = 0; i < RELATION_COUNT; i++) {
            String entityCode = entityCodes.get(i);
            String relaEntityCode = entityCodes.get(ENTITY_COUNT - 1 - i);
            
            // 构造请求参数
            JSONObject requestBody = new JSONObject();
            requestBody.put("graphEntityCode", "ENTITY_KnowledgeGraph2");
            requestBody.put("entityCode", entityCode);
            requestBody.put("relaEntityCode", relaEntityCode);
            
            // 构造关联属性列表
            List<JSONObject> relaPropList = new ArrayList<>();
            
            JSONObject prop1 = new JSONObject();
            prop1.put("entityRelaPropCode", "relationCode");
            prop1.put("entityRelaPropValue", "REF_baohan");
            relaPropList.add(prop1);
            
            JSONObject prop2 = new JSONObject();
            prop2.put("entityRelaPropCode", "relationName");
            prop2.put("entityRelaPropValue", "包含");
            relaPropList.add(prop2);
            
            requestBody.put("relaPropList", relaPropList);
            
            // 发送POST请求
            try (HttpResponse response = HttpRequest.post(ADD_RELATION_URL)
                    .body(requestBody.toJSONString())
                    .execute()) {
                if (response.isOk()) {
                    log.info("实体关系添加成功: {} <-> {}", entityCode, relaEntityCode);
                } else {
                    log.error("实体关系添加失败: {} <-> {}, 响应码: {}", entityCode, relaEntityCode, response.getStatus());
                }
            }
        }


        // 3.建立反向关系
        for (int i = 0; i < RELATION_COUNT; i++) {
            String entityCode = entityCodes.get(ENTITY_COUNT - 1 - i);
            String relaEntityCode = entityCodes.get(i);

            // 构造请求参数
            JSONObject requestBody = new JSONObject();
            requestBody.put("graphEntityCode", "ENTITY_KnowledgeGraph2");
            requestBody.put("entityCode", entityCode);
            requestBody.put("relaEntityCode", relaEntityCode);

            // 构造关联属性列表
            List<JSONObject> relaPropList = new ArrayList<>();

            JSONObject prop1 = new JSONObject();
            prop1.put("entityRelaPropCode", "relationCode");
            prop1.put("entityRelaPropValue", "REF_shuyu");
            relaPropList.add(prop1);

            JSONObject prop2 = new JSONObject();
            prop2.put("entityRelaPropCode", "relationName");
            prop2.put("entityRelaPropValue", "属于");
            relaPropList.add(prop2);

            requestBody.put("relaPropList", relaPropList);

            // 发送POST请求
            try (HttpResponse response = HttpRequest.post(ADD_RELATION_URL)
                    .body(requestBody.toJSONString())
                    .execute()) {
                if (response.isOk()) {
                    log.info("实体关系添加成功: {} <-> {}", entityCode, relaEntityCode);
                } else {
                    log.error("实体关系添加失败: {} <-> {}, 响应码: {}", entityCode, relaEntityCode, response.getStatus());
                }
            }
        }
        
        log.info("测试完成");
    }
    
    /**
     * 批量删除实体
     */
    @Test
    public void testDeleteEntities() {
        // 构造要删除的实体code列表
        List<String> entityCodes = new ArrayList<>();
        for (int i = 1; i <= ENTITY_COUNT; i++) {
            entityCodes.add("ENTITY_yjh_1103_" + i);
        }
        
        // 发送POST请求删除实体
        try (HttpResponse response = HttpRequest.post(DELETE_ENTITY_URL)
                .body(JSON.toJSONString(entityCodes))
                .execute()) {
            if (response.isOk()) {
                log.info("实体删除成功，删除的实体数量: {}", entityCodes.size());
            } else {
                log.error("实体删除失败，响应码: {}", response.getStatus());
            }
        }
        
        log.info("删除测试完成");
    }
}