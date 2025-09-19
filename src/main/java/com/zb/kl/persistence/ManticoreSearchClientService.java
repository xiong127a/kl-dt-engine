package com.zb.kl.persistence;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.manticoresearch.client.ApiException;
import com.manticoresearch.client.api.IndexApi;
import com.manticoresearch.client.api.SearchApi;
import com.manticoresearch.client.api.UtilsApi;
import com.manticoresearch.client.model.*;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import com.zb.kl.util.QueryConverter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: wyt
 * @CreateTime: 2025-08-11  11:28
 * @Description: ManticoreSearch向量搜索
 */
@Slf4j
@Service
public class ManticoreSearchClientService implements EmbeddingSearchService {

    private final UtilsApi utilsApi;
    private final IndexApi indexApi;
    private final SearchApi searchApi;
    public ManticoreSearchClientService(UtilsApi utilsApi, IndexApi indexApi, SearchApi searchApi) {
        this.utilsApi = utilsApi;
        this.indexApi = indexApi;
        this.searchApi = searchApi;
    }

    @Value("${embedding.apiUrl}")
    private String embeddingBaseUrl;
    @Value("${embedding.apiPath}")
    private String embeddingApiPath;
    @Value("${embedding.model}")
    private String embeddingModel;
    @Value("${embedding.apiKey}")
    private String embeddingApiKey;
    @Value("${embedding.dim}")
    private int embeddingDim;

    @Value("${rerank.apiUrl}")
    private String rankBaseUrl;
    @Value("${rerank.model}")
    private String rankModel;
    @Value("${rerank.apiKey}")
    private String rankApiKey;
    @Value("${rerank.apiPath}")
    private String rankaApiPath;

    @Override
    public SqlResponse exeSql(String body, Boolean rawResponse) {
        try {
            return utilsApi.sql(body, rawResponse);
        } catch (ApiException e) {
            throw new RuntimeException(e);
        }
    }

    @SneakyThrows
    @Override
    public SqlResponse create(List<ColumnDefinition> columns) {
        String tableName = columns.get(0).getTableName();
        StringBuilder sqlBuilder = new StringBuilder();
        // 删除表IfExists
//        sqlBuilder.append("drop table if exists ").append(tableName).append(";\n");
        // 创建表
        sqlBuilder.append("create table if not exists ").append(tableName).append("(\n");
        // 添加字段定义
        for (int i = 0; i < columns.size(); i++) {
            ColumnDefinition col = columns.get(i);
            sqlBuilder.append("    ").append(col.getColumnName()).append(" ").append(col.getColumnType());
            // 如果是向量类型，添加向量相关属性
            if (col.getIsVector() != null && col.getIsVector()) {
                sqlBuilder.append(" knn_type='hnsw' knn_dims='768' hnsw_similarity='cosine'");
            }
            // 如果不是最后一个字段，添加逗号
            if (i < columns.size() - 1) {
                sqlBuilder.append(",");
            }
            sqlBuilder.append("\n");
        }
        // 添加表级属性（固定配置）
        sqlBuilder.append(")charset_table='english,cjk,0..9,chinese' morphology='stem_en,icu_chinese'");
        System.out.println(sqlBuilder);
        log.info("{}", sqlBuilder);
        return utilsApi.sql(sqlBuilder.toString(), true);
    }

    @SneakyThrows
    @Override
    public SqlResponse addColumn(ColumnDefinition c) {
        String deleteColumn = "alter table "+c.getTableName()+" add column "+c.getColumnName()+" "+c.getColumnType();
        // 浮点数向量类型
        if(c.getIsVector() != null && c.getIsVector()){
            deleteColumn += " knn_type='hnsw' knn_dims='768' hnsw_similarity='cosine'";
        }
        log.info("addColumn {}", deleteColumn);
        return utilsApi.sql(deleteColumn, true);
    }

    @SneakyThrows
    @Override
    public SqlResponse deleteColumn(String tableName, String columnName) {
        String deleteColumn = "alter table "+tableName+" drop column "+columnName;
        return utilsApi.sql(deleteColumn, true);
    }

    @SneakyThrows
    @Override
    public SuccessResponse insert(TableData tableData) {
        // 参数校验
        if (tableData == null || StrUtil.isBlank(tableData.getTableName())) {
            throw new IllegalArgumentException("表名不能为空");
        }
        if (tableData.getDocumentData() == null || tableData.getDocumentData().isEmpty()) {
            throw new IllegalArgumentException("文档数据不能为空");
        }
        Map<String, Object> map = tableData.getDocumentData().stream().collect(Collectors.toMap(ColumnValue::getColumnName, columnValue -> {
            if (columnValue.getIsVector() != null && columnValue.getIsVector()) {
                return getTextEmbedding(columnValue.getColumnValue().toString());
            } else {
                return columnValue.getColumnValue();
            }
        }));
        InsertDocumentRequest newDoc = new InsertDocumentRequest();
        newDoc.table(tableData.getTableName()).id(IdUtil.getSnowflakeNextId()).setDoc(map);
        // 创建并执行插入请求
        return indexApi.insert(newDoc);
    }

    @SneakyThrows
    @Override
    public Object update(UpdateTableData updateData) {
        // 参数校验
        if (updateData == null || StrUtil.isBlank(updateData.getTableName())) {
            throw new IllegalArgumentException("表名不能为空");
        }
        if (updateData.getDocumentData() == null || updateData.getDocumentData().isEmpty()) {
            throw new IllegalArgumentException("更新数据不能为空");
        }
        if (updateData.getQueryConditions() == null || updateData.getQueryConditions().isEmpty()) {
            throw new IllegalArgumentException("查询条件不能为空");
        }
        // 将更新数据转换为Map形式便于处理
        Map<String, Object> updateMap = updateData.getDocumentData().stream()
                .collect(Collectors.toMap(ColumnValue::getColumnName, ColumnValue::getColumnValue));
        Set<String> vectorFields = getTableFieldsByType(updateData.getTableName(), true);
        if (vectorFields != null && !vectorFields.isEmpty()) {
            boolean isVector = updateData.getDocumentData().stream().map(ColumnValue::getColumnName)
                    .anyMatch(vectorFields::contains);
            if (isVector) {
                // 构建WHERE子句
                String whereClause = updateData.getQueryConditions().entrySet().stream()
                        .map(entry -> formatCondition(entry.getKey(), entry.getValue()))
                        .collect(Collectors.joining(" AND "));
                // 查询数据
                String selectSql = "select * from " + updateData.getTableName() + " where " + whereClause;
                SqlResponse result = utilsApi.sql(selectSql, true);
                if (result != null && result.getActualInstance() != null) {
                    JSONArray data = JSONUtil.parseArray(result.getActualInstance());
                    JSONArray jsonArray = data.getJSONObject(0).getJSONArray("data");
                    if(jsonArray != null && !jsonArray.isEmpty()){
                        JSONObject jsonObject = jsonArray.getJSONObject(0);
                        jsonObject.forEach((key, value) -> {
                            // 如果更新数据中不包含该字段，则从原数据中获取
                            if (!updateMap.containsKey(key)) {
                                updateMap.put(key, value);
                            }
                        });
                    }
                }
                // 删除数据
                String deleteSql = "delete from " + updateData.getTableName() + " where " + whereClause;
                utilsApi.sql(deleteSql, true);
                // 重新插入数据
                List<ColumnValue> columns = new ArrayList<>();
                for(Map.Entry<String, Object> entry : updateMap.entrySet()){
                    if("id".equals(entry.getKey())){
                        continue;
                    }
                    ColumnValue columnValue = new ColumnValue().setColumnName(entry.getKey()).setColumnValue(entry.getValue());
                    if(vectorFields.contains(entry.getKey())){
                        columnValue.setIsVector(true);
                    }
                    columns.add(columnValue);
                }

                TableData insetDoc = new TableData();
                insetDoc.setTableName(updateData.getTableName());
                insetDoc.setDocumentData(columns);
                return insert(insetDoc);
            }
        }


        QueryFilter queryFilter = new QueryFilter();
        queryFilter.equalsDef(updateData.getQueryConditions());

        UpdateDocumentRequest updateDoc = new UpdateDocumentRequest();
        updateDoc.table(updateData.getTableName()).query(queryFilter).setDoc(updateMap);
        return indexApi.update(updateDoc);
    }

    @SneakyThrows
    @Override
    public SqlResponse delete(String tableName, Map<String, Object> queryConditions) {
        // 构建 WHERE 子句
        String whereClause = queryConditions.entrySet().stream()
                .map(entry -> formatCondition(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(" AND "));

        String deleteSql = "DELETE FROM " + tableName + " WHERE " + whereClause;
        return utilsApi.sql(deleteSql, true);
    }

    @SneakyThrows
    @Override
    public SearchResponse search(int limit, String queryParam, String vectorField, String tableName) {
        // 字符向量化
        JSONArray embeddingArray = getTextEmbedding(queryParam);

        SearchRequest searchRequest = new SearchRequest();

        List<BigDecimal> queryVector = embeddingArray.toList(BigDecimal.class);
        KnnQuery knnQuery = new KnnQuery();
        knnQuery.k(limit).field(vectorField).queryVector(queryVector);

        Set<String> vectorFields = getTableFieldsByType(tableName, false);
        List<String> fields = new ArrayList<>(vectorFields);
        searchRequest.source(fields);
        searchRequest.table(tableName).knn(knnQuery);
        return searchApi.search(searchRequest);
    }

    public Object fullTextSearch(String json){
        SearchRequest searchRequest = new SearchRequest();
        searchRequest.table("wyt_test");
        // 设置返回字段
        searchRequest.source("name,age,preference");

        SearchQuery searchQuery = QueryConverter.convertToSearchQuery(json);
        searchRequest.query(searchQuery);
        try {
            return searchApi.search(searchRequest);
        } catch (ApiException e) {
            throw new RuntimeException(e);
        }
    }

    public String get11(){
        List<String> list = List.of("人工智能起源于20世纪50年代，图灵测试是早期重要概念","深度学习在2010年后取得突破性进展","机器学习是人工智能的重要分支技术");
        Map<String,  Object> param = Map.of("model", "bce-reranker-base_v1", "query", "人工智能的发展历史", "documents", list);
        String url = "http://192.168.20.68:3002/v1/rerank";
        HttpRequest request = HttpRequest.post(url)
                .header("Content-Type", "application/json").header("Authorization", "Bearer your-api-key")
                .body(JSONUtil.toJsonStr( param));
        return request.execute().body();
    }

    @Override
    public EmbeddingParam getEmbeddingParam() {
        return new EmbeddingParam().setBaseUrl(embeddingBaseUrl)
                .setApiPath(embeddingApiPath)
                .setModel(embeddingModel)
                .setApiKey(embeddingApiKey)
                .setDim(embeddingDim);
    }

    @Override
    public RerankerParam getRerankerParam() {
        return new RerankerParam().setApiUrl(rankBaseUrl)
                .setModel(rankModel)
                .setApiKey(rankApiKey)
                .setApiPath(rankaApiPath);
    }

}
