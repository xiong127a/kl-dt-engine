package com.zb.kl.busi.controller;

import com.zb.kl.kldtppp.entity.dto.ColumnDefinition;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtppp.entity.dto.UpdateTableData;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import com.zb.kl.persistence.ManticoreSearchClientService;
import lombok.AllArgsConstructor;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author: wyt
 * @CreateTime: 2025-08-11  16:54
 * @Description: 向量搜索
 */
@RestController
@AllArgsConstructor
@RequestMapping("/manticoreSearch")
public class ManticoreSearchTestController {

    private final EmbeddingSearchService embeddingSearchService;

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
                JSONObject source = hit.getJSONObject("source");
                System.out.println( source.get("name")+ "  "+ source.get("age")+ "  "+ source.get("preference"));
            }
        }
        return obj;
    }

    @GetMapping("/get2222")
    public Object get2222(){
        String json = """
                {
                	"filters": [
                		{
                			"fieldName": "weight",
                			"type": "GE",
                			"value": 50
                		},
                		{
                			"fieldName": "weight",
                			"type": "LE",
                			"value": 60
                		}
                	],
                	"type": "AND"
                }
                """;
        ManticoreSearchClientService service = (ManticoreSearchClientService) embeddingSearchService;
        return service.fullTextSearch(json);
    }

    @GetMapping("/get111")
    public Object get111(){
        ManticoreSearchClientService service = (ManticoreSearchClientService) embeddingSearchService;
        String json = service.get11();
        JSONObject object = new JSONObject( json);
        if(object.has("results")){
            // 将JSONArray转换为List进行排序
            List<JSONObject> resultsList = new ArrayList<>();
            JSONArray array = object.getJSONArray("results");
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                resultsList.add(obj);
            }
            // 使用Stream API排序
            List<JSONObject> sortedList = resultsList.stream()
                    .sorted(Comparator.comparingInt(obj -> obj.getInt("index")))
                    .toList();
            JSONObject firstResult = sortedList.get(0);
            String  text = firstResult.getJSONObject("document").getString("text");
            System.out.println(text);
        }
        return service.get11();
    }
}
