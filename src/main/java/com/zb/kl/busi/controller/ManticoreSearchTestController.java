package com.zb.kl.busi.controller;

import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtppp.entity.dto.ColumnDefinition;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtppp.entity.dto.UpdateTableData;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import com.zb.kl.kldtskeleton.skeleton.service.KnowledgeGraphService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @Author: wyt
 * @CreateTime: 2025-08-11  16:54
 * @Description: 向量搜索
 */
@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("/manticoreSearch")
public class ManticoreSearchTestController {

    private final EmbeddingSearchService embeddingSearchService;
    private final KnowledgeGraphService knowledgeGraphService;

    /**
     * desc tableName
     * drop table if exists tableName;
     */
    @GetMapping("/exeSql")
    public Object exeSql(String body, Boolean rawResponse){
        return embeddingSearchService.exeSql(body, rawResponse);
    }

    @PostMapping("/create")
    public Object create(@RequestBody List<ColumnDefinition> columns){
        return embeddingSearchService.create(columns);
    }

    @PostMapping("/deleteColumn")
    public Object deleteColumn(String tableName, String columnName){
        return embeddingSearchService.deleteColumn(tableName, columnName);
    }

    @PostMapping("/addColumn")
    public Object addColumn(@RequestBody ColumnDefinition c){
        return embeddingSearchService.addColumn(c);
    }

    @PostMapping("/insert")
    public Object insert(@RequestBody TableData tableData){
        return embeddingSearchService.insert(tableData);
    }

    @PostMapping("/update")
    public Object update(@RequestBody UpdateTableData updateData){
        return embeddingSearchService.update(updateData);
    }

    @GetMapping("/delete")
    public Object delete(String tableName, @RequestBody Map<String, Object> queryConditions){
        return embeddingSearchService.delete(tableName, queryConditions);
    }

    @GetMapping("/Search")
    public Object search(int limit, String queryParam, String vectorField, String tableName){
        Object obj = embeddingSearchService.search(limit, queryParam, vectorField, tableName);
        JSONObject object = new JSONObject( obj);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            JSONArray hits = object.getJSONArray("hits");
            for (int i = 0; i < hits.length(); i++) {
                JSONObject hit = hits.getJSONObject(i);
                int score = hit.getInt("score");
                JSONObject source = hit.getJSONObject("source");
                log.info("score={},source={}", score, source);
                //System.out.println( source.get("name")+ "  "+ source.get("age")+ "  "+ source.get("preference"));
            }
        }
        return obj;
    }

    @PostMapping("/preciseSearch")
    public Object preciseSearch(@RequestBody Map<String, Object> map, String tableName, Integer offset, Integer limit){
        return  embeddingSearchService.preciseSearch(map, tableName, offset, limit);
    }

    @PostMapping("/compoundQuery")
    public Object compoundQuery(int limit, String queryParam, String vectorField, String tableName, @RequestBody Map<String, Object> queryConditions){
        return embeddingSearchService.compoundQuery(limit, queryParam, vectorField, tableName, queryConditions);
    }

    /**
     * 将所有实体保存到manticore
     * @return
     */
    @Operation(summary = "将所有元素实体保存到manticore")
    @GetMapping("/saveAllEntityToManticore")
    public APIResponse<Object> saveAllEntityToManticore(@RequestParam(required = false) String abilityCode){
        return knowledgeGraphService.saveAllEntityToManticore(abilityCode);
    }

    @GetMapping("/getEntityFromVectorDBAndRerank")
    public APIResponse<Object> getEntityFromVectorDBAndRerank(Integer limit, String queryContent, Double minScore, @RequestBody JSONObject filterCollection){
        return knowledgeGraphService.getEntityFromVectorDBAndRerank(limit, queryContent, minScore, filterCollection);
    }
}
