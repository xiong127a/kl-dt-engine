package com.zb.kl.persistence;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.manticoresearch.client.ApiClient;
import com.manticoresearch.client.ApiException;
import com.manticoresearch.client.api.IndexApi;
import com.manticoresearch.client.api.SearchApi;
import com.manticoresearch.client.api.UtilsApi;
import com.manticoresearch.client.model.*;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author: wyt
 * @CreateTime: 2025-08-11  11:28
 * @Description: ManticoreSearch向量搜索
 */
@Slf4j
@Service
public class ManticoreSearchClientService implements EmbeddingSearchService {

    private static final int knn_dims = 1024;//768;//1024;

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
    public Object exeSql(String body, Boolean rawResponse) {
        try {
            SqlResponse response = utilsApi.sql(body, rawResponse);
            if(response.getActualInstance() != null){
                return response.getActualInstance();
            }else{
                return response;
            }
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
                sqlBuilder.append(" knn_type='hnsw' knn_dims='"+knn_dims+"' hnsw_similarity='cosine'");
            }
            // 如果不是最后一个字段，添加逗号
            if (i < columns.size() - 1) {
                sqlBuilder.append(",");
            }
            sqlBuilder.append("\n");
        }
        // 添加表级属性（固定配置）
        sqlBuilder.append(")charset_table='english,cjk,0..9,chinese' morphology='stem_en,icu_chinese'");
        System.out.println("[Manticore create table sql] " + sqlBuilder);
        log.info("[Manticore create table sql] {}", sqlBuilder);
        return utilsApi.sql(sqlBuilder.toString(), true);
    }

    @SneakyThrows
    @Override
    public SqlResponse addColumn(ColumnDefinition c) {
        String deleteColumn = "alter table " + c.getTableName() + " add column " + c.getColumnName() + " " + c.getColumnType();
        // 浮点数向量类型
        if (c.getIsVector() != null && c.getIsVector()) {
            deleteColumn += " knn_type='hnsw' knn_dims='"+knn_dims+"' hnsw_similarity='cosine'";
        }
        log.info("addColumn {}", deleteColumn);
        return utilsApi.sql(deleteColumn, true);
    }

    @SneakyThrows
    @Override
    public SqlResponse deleteColumn(String tableName, String columnName) {
        String deleteColumn = "alter table " + tableName + " drop column " + columnName;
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
                    if (jsonArray != null && !jsonArray.isEmpty()) {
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
                for (Map.Entry<String, Object> entry : updateMap.entrySet()) {
                    if ("id".equals(entry.getKey())) {
                        continue;
                    }
                    ColumnValue columnValue = new ColumnValue().setColumnName(entry.getKey()).setColumnValue(entry.getValue());
                    if (vectorFields.contains(entry.getKey())) {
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

    /**
     * 根据类型获取表字段列表
     * @param tableName 表名
     * @param vector true获取向量字段，false获取非向量字段
     */
    public Set<String> getTableFieldsByType(String tableName, boolean vector) throws  Exception{
        Set<String> fields = new HashSet<>();
        Object result = exeSql("DESCRIBE " + tableName, true);
        if (result != null) {
            JSONArray data = JSONUtil.parseArray(result);
            JSONArray jsonArray = data.getJSONObject(0).getJSONArray("data");
            fields = jsonArray.stream()
                    .filter(json -> {
                        boolean isVectorType = "float_vector".equals(((JSONObject) json).getStr("Type"));
                        return vector == isVectorType;
                    })
                    .map(json -> ((JSONObject) json).getStr("Field"))
                    .collect(Collectors.toSet());
        }
        return fields;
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
        searchRequest.table(tableName).knn(knnQuery).limit(limit);
        return searchApi.search(searchRequest);
    }

    @Override
    public Object preciseSearch(Map<String, Object> queryConditions, String tableName, Integer offset, Integer limit) {
        List<QueryFilter> queryFilters = getQueryFilters(queryConditions);
        SearchQuery searchQuery = new SearchQuery();
        searchQuery.bool(new BoolFilter().must(queryFilters));
        SearchResponse resp = null;
        try {
            SearchRequest req = new SearchRequest()
                    .table(tableName).query(searchQuery).offset(offset).limit(limit);
            // 查询字段
            Set<String> vectorFields = getTableFieldsByType(tableName, false);
            List<String> fields = new ArrayList<>(vectorFields);
            req.source(fields);
            resp = searchApi.search(req);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return resp;
    }

    /**
     * 创建查询条件
     * @param map 查询条件
     * @return 查询条件
     */
    public List<QueryFilter> getQueryFilters(Map<String, Object> map) {
        List<QueryFilter> queryFilters = new ArrayList<>();
        for(Map.Entry<String, Object> entry : map.entrySet()){
            QueryFilter qf = new QueryFilter();
            if (entry.getValue() instanceof List) {
                qf.setIn(Map.of(entry.getKey(), entry.getValue()));
            } else {
                qf.setEquals(Map.of(entry.getKey(), entry.getValue()));
            }
            queryFilters.add(qf);
        }
        return queryFilters;
    }

    @Override
    public SearchResponse compoundQuery(int limit, String queryParam, String vectorField, String tableName, Map<String, Object> queryConditions) {
        // 创建顶层的 QueryFilter，用于作为 KnnQuery 的 filter
        QueryFilter combinedFilter = null;
        if(queryConditions != null && !queryConditions.isEmpty()){
            List<QueryFilter> queryFilters = getQueryFilters(queryConditions);
            // 创建顶层的 QueryFilter，用于作为 KnnQuery 的 filter
            BoolFilter boolFilter = new BoolFilter().must(queryFilters);
            combinedFilter = new QueryFilter();
            combinedFilter.bool(boolFilter);
        }
        // 字符向量化
        JSONArray embeddingArray = getTextEmbedding(queryParam);
        List<BigDecimal> queryVector = embeddingArray.toList(BigDecimal.class);
        KnnQuery knnQuery = new KnnQuery();
        knnQuery.k(limit).field(vectorField.toLowerCase()).queryVector(queryVector);
        if(combinedFilter != null){
            knnQuery.filter(combinedFilter);
        }
        try{
//            System.out.println("knn query:"+ knnQuery);
            Set<String> vectorFields = getTableFieldsByType(tableName, false);
            List<String> fields = new ArrayList<>(vectorFields);
            SearchRequest req = new SearchRequest();
            //aggs默认设置宽余对象,会导致出参中没有返回余弦距离_knn_dist,设置成null即可
            req.setAggs(null);
            req.source(fields);
            req.table(tableName).knn(knnQuery).limit(limit);
//            System.out.println("search req:"+ req);
            return searchApi.search(req);
        }catch (Exception e){
            throw new RuntimeException(e);
        }
    }

    @Override
    public EmbeddingParam getEmbeddingParam() {
        return new EmbeddingParam().setBaseUrl(embeddingBaseUrl)
                .setApiPath(embeddingApiPath)
                .setModel(embeddingModel)
                .setApiKey(embeddingApiKey)
                .setDim(embeddingDim);

//        return new EmbeddingParam().setBaseUrl("http://192.168.20.68:3001")
//                .setApiPath("/v1/embeddings")
//                .setModel("bce-embedding-base_v1")
//                .setApiKey("Bearer your-api-key")
//                .setDim(768);
    }

    @Override
    public RerankerParam getRerankerParam() {
        return new RerankerParam().setApiUrl(rankBaseUrl)
                .setModel(rankModel)
                .setApiKey(rankApiKey)
                .setApiPath(rankaApiPath);
    }

    @SneakyThrows
    @Override
    public SearchResponse fullSearch(int limit, String queryParam, String vectorField, String tableName, List<String> fileCodeList) {
        Map<String,Object> map = new HashMap<>();
        map.put(vectorField, queryParam);

        SearchQuery searchQuery = new SearchQuery();
        searchQuery.match(map);
        QueryFilter queryFilters = new QueryFilter();
        if (!fileCodeList.isEmpty()) {
            queryFilters.setIn(Map.of("file_code", fileCodeList));
            BoolFilter boolFilter = new BoolFilter();
//            boolFilter.addMustNotItem(queryFilters);
            boolFilter.addMustItem(queryFilters);
            searchQuery.bool(boolFilter);
        }
        SearchResponse resp = null;
        try {
            SearchRequest req = new SearchRequest()
                    .table(tableName).query(searchQuery).limit(limit);
            // 查询字段
            Set<String> vectorFields = getTableFieldsByType(tableName, false);
            List<String> fields = new ArrayList<>(vectorFields);
            req.source(fields);
            resp = searchApi.search(req);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return resp;
    }
    public String rankTest() {
        List<String> list = List.of("人工智能起源于20世纪50年代，图灵测试是早期重要概念", "深度学习在2010年后取得突破性进展", "机器学习是人工智能的重要分支技术");
        Map<String, Object> param = Map.of("model", "bce-reranker-base_v1", "query", "人工智能的发展历史", "documents", list);
        String url = "http://192.168.20.68:3002/v1/rerank";
        HttpRequest request = HttpRequest.post(url)
                .header("Content-Type", "application/json").header("Authorization", "Bearer your-api-key")
                .body(JSONUtil.toJsonStr(param));
        String json = request.execute().body();
        org.json.JSONObject object = new org.json.JSONObject(json);
        if (object.has("results")) {
            // 将JSONArray转换为List进行排序
            List<org.json.JSONObject> resultsList = new ArrayList<>();
            org.json.JSONArray array = object.getJSONArray("results");
            for (int i = 0; i < array.length(); i++) {
                org.json.JSONObject obj = array.getJSONObject(i);
                resultsList.add(obj);
            }
            // 使用Stream API排序
            List<org.json.JSONObject> sortedList = resultsList.stream()
                    .sorted(Comparator.comparingInt(obj -> obj.getInt("index")))
                    .toList();
            org.json.JSONObject firstResult = sortedList.get(0);
            String text = firstResult.getJSONObject("document").getString("text");
            System.out.println(text);
        }
        return json;
    }

    public static void main(String[] args) throws ApiException {
        RerankerParam param = new RerankerParam();
        param.setApiUrl("http://192.168.20.68:3002")
                .setModel("bce-reranker-base_v1")
                .setApiKey("Bearer your-api-key")
                .setApiPath("v1/rerank");
        // 创建客户端和API实例
        ApiClient defaultClient = com.manticoresearch.client.Configuration.getDefaultApiClient();
        defaultClient.setBasePath("http://192.168.6.86:9308");
        IndexApi indexApi = new IndexApi(defaultClient);
        UtilsApi utilsApi = new UtilsApi(defaultClient);
        SearchApi searchApi = new SearchApi(defaultClient);

        ManticoreSearchClientService service = new ManticoreSearchClientService(utilsApi, indexApi, searchApi);
//        matchQuery(service);
        Map<String,Object> map = new HashMap<>();
        map.put("chunktext", "加班");
        SearchQuery searchQuery = new SearchQuery();
        searchQuery.match(map);
        QueryFilter queryFilters = new QueryFilter();
        ArrayList fileCodeList = new ArrayList<>();

        fileCodeList.add(37019);
        fileCodeList.add(39720);
        if (!fileCodeList.isEmpty()) {
            queryFilters.setIn(Map.of("endoffset", fileCodeList));
            BoolFilter boolFilter = new BoolFilter();
//            boolFilter.addMustNotItem(queryFilters);
            boolFilter.addMustItem(queryFilters);
            searchQuery.bool(boolFilter);
        }
        System.out.println(searchQuery);
        SearchResponse resp = null;
        try{
            SearchRequest req = new SearchRequest()
                    .table("knowledge_base_chunk_vector").query(searchQuery);
            resp = searchApi.search(req);
            System.out.println(resp);
        }catch (Exception e){
            throw new RuntimeException(e);
        }





//        Map<String, Object> filterCollection = new HashMap<>();
//        filterCollection.put("abilityCode", "15523003548256");
//        filterCollection.put("twinCode", "DT_MilitaryIncident");
////        filterCollection.put("organizationCode", "ENTITY_tupu");
//        String string = "{\"entityName\":\"瓷器\",\"propertyList\":[{\"propertyCode\":\"PROP_eventRelationship\",\"attributes\":{\"Attr_name\":\"瓷器\",\"Attr_supportingText\":\"景德镇瓷器，江西省景德镇市特产，中国国家地理标志产品\"}}]}";
//        Object obj = service.compoundQuery(10, string, "entityAttributesVector", "digital_twin_entity", null);
//        org.json.JSONObject object = new org.json.JSONObject( obj);
//        if(object.has("hits")){
//            object = object.getJSONObject("hits");
//            org.json.JSONArray hits = object.getJSONArray("hits");
//            for (int i = 0; i < hits.length(); i++) {
//                org.json.JSONObject hit = hits.getJSONObject(i);
//                org.json.JSONObject source = hit.getJSONObject("source");
//                System.out.println(source.getString("entityid"));
//            }
//        }
    }

    /**
     * 复合查询方法
     */
    public static void matchQuery(ManticoreSearchClientService service) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", "小王");
        map.put("age", 18);

        String query = """
                {"entityName":"深度学习","propertyList":[{"propertyCode":"事件关系","attributes":{"Attr_name":"深度学习","Attr_supportingText":"深度学习(Deep Learning)特指基于深层神经网络模型和方法的机器学习"}}]}
                """;
        Object o = service.compoundQuery(10, query, "entityAttributesVector", "digital_twin_entity", null);
//        Object o = service.compoundQuery(10, "我命由我不由天", "personalintroduction", "wyt_test", null);
        System.out.println( o);
        List<org.json.JSONObject> hitsList = filteredHitsTwo(o);

        for(org.json.JSONObject hit : hitsList){
            org.json.JSONObject source = hit.getJSONObject("source");
            System.out.println(source.getString("entityid"));
            System.out.println(source.getString("attributes"));
        }

    }

    public static List<org.json.JSONObject> filteredHitsTwo(Object o){
        // 1. 提取所有命中项和它们的 knnDist
        List<org.json.JSONObject> allHits = new ArrayList<>();
        List<Double> distances = new ArrayList<>();
        org.json.JSONObject object = new org.json.JSONObject( o);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            org.json.JSONArray hits = object.getJSONArray("hits");
            for (int i = 0; i < hits.length(); i++) {
                org.json.JSONObject hit = hits.getJSONObject(i);
                allHits.add(hit);
                Double knnDist = hit.getDouble("knnDist");
                if(knnDist != null){
                    distances.add(knnDist);
                }
            }
        }

        final double SECOND_MAX_DIST = 0.5;

        List<Double> workingDistances = distances;

        if (distances.size() >= 2 && distances.get(0) < 0.1) {
            double secondDist = distances.get(1);
            if (secondDist <= SECOND_MAX_DIST) {
                workingDistances = distances.subList(1, distances.size()); // 从第二个开始
            }
        }

        // 计算相邻距离的间隔 (gap)
        List<Double> gaps = new ArrayList<>();
        for (int i = 1; i < workingDistances.size(); i++) {
            double gap = workingDistances.get(i) - workingDistances.get(i - 1);
            gaps.add(gap);
        }
        // 计算所有相邻距离差值（gaps）的平均值
        double avgGap = gaps.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        // 将平均间隔乘以2 设置显著间隔阈值
        double thresholdGap = avgGap * 1.5;

        int splitIndex = -1;
        for (int i = 0; i < gaps.size(); i++) {
            if (gaps.get(i) > thresholdGap) {
                splitIndex = i;
                break;
            }
        }

        // 如果没找到，使用最大间隔
        if (splitIndex == -1 && !gaps.isEmpty()) {
            double maxGap = Collections.max(gaps);
            splitIndex = gaps.indexOf(maxGap);
        }

        // 使用 splitIndex 位置的值作为阈值
        double dynamicThreshold = distances.get(distances.size() - 1);
        if (splitIndex >= 0) {
            dynamicThreshold = distances.get(splitIndex - 1); // 不是 get(splitIndex + 1)
        }

        // 最终阈值：取动态阈值和硬性上限的最小值
        double finalThreshold = Math.min(dynamicThreshold, 0.6);

        List<org.json.JSONObject> filteredHits = new ArrayList<>();
        for (int i = 0; i < allHits.size(); i++) {
            org.json.JSONObject hit = allHits.get(i);
            Double dist = distances.get(i);

            if (dist != null && dist <= finalThreshold) {
                filteredHits.add(hit);
            }
        }

        return filteredHits;
    }



    public static List<org.json.JSONObject> filteredHits(Object o){
        // 1. 提取所有命中项和它们的 knnDist
        List<org.json.JSONObject> allHits = new ArrayList<>();
        List<Double> distances = new ArrayList<>();
        org.json.JSONObject object = new org.json.JSONObject( o);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            org.json.JSONArray hits = object.getJSONArray("hits");
            for (int i = 0; i < hits.length(); i++) {
                org.json.JSONObject hit = hits.getJSONObject(i);
                allHits.add(hit);
                Double knnDist = hit.getDouble("knnDist");
                if(knnDist != null){
                    distances.add(knnDist);
                }
            }
        }
        // 计算相邻距离的间隔 (gap)
        List<Double> gaps = new ArrayList<>();
        for (int i = 1; i < distances.size(); i++) {
            double gap = distances.get(i) - distances.get(i - 1);
            gaps.add(gap);
        }
        // 计算所有相邻距离差值（gaps）的平均值
        double avgGap = gaps.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        // 将平均间隔乘以2 设置显著间隔阈值
        double thresholdGap = avgGap * 2;

        // 遍历所有间隔值，找到第一个超过阈值的显著间隔
        // 正常情况下，相邻结果的距离差值应该比较小
        // 当出现显著间隔时，说明后面的结果质量急剧下降
        int splitIndex = -1;
        for (int i = 0; i < gaps.size(); i++) {
            if (gaps.get(i) > thresholdGap) {
                splitIndex = i;
                break;
            }
        }

        // 如果没找到，使用最大间隔
        if (splitIndex == -1 && !gaps.isEmpty()) {
            double maxGap = Collections.max(gaps);
            splitIndex = gaps.indexOf(maxGap);
        }

        // 计算动态阈值
//        double dynamicThreshold = distances.get(distances.size() - 1); // 默认为最大值
//        if (splitIndex >= 0 && splitIndex + 1 < distances.size()) {
//            dynamicThreshold = distances.get(splitIndex + 1);
//        }
        // 使用 splitIndex 位置的值作为阈值
        double dynamicThreshold = distances.get(distances.size() - 1);
        if (splitIndex >= 0) {
            dynamicThreshold = distances.get(splitIndex); // 不是 get(splitIndex + 1)
        }

        // 最终阈值：取动态阈值和硬性上限的最小值
        double finalThreshold = Math.min(dynamicThreshold, 0.6);

        List<org.json.JSONObject> filteredHits = new ArrayList<>();
        // 过滤结果
        for (int i = 0; i < allHits.size(); i++) {
            org.json.JSONObject hit = allHits.get(i);
            Double dist = distances.get(i);

            if (dist != null && dist <= finalThreshold) {
                filteredHits.add( hit);
            }
        }
        return filteredHits;
    }

    public static void preciseSearch(ManticoreSearchClientService service){
        Map<String, Object> map = new HashMap<>();
        map.put("name", "小王");
        map.put("age", 21);
        Object object = service.preciseSearch(map, "wyt_test", 0, 10);
        System.out.println(object);
    }

}
