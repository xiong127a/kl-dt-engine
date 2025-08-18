package com.zb.kl.busi.controller;

import com.zb.kl.kldtppp.entity.dto.ColumnDefinition;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtppp.entity.dto.UpdateTableData;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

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
        return embeddingSearchService.search(limit, queryParam, vectorField, tableName);
    }
}
