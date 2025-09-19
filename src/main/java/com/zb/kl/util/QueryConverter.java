package com.zb.kl.util;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manticoresearch.client.model.QueryFilter;
import com.manticoresearch.client.model.SearchQuery;
import com.manticoresearch.client.model.SearchRequest;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: wyt
 * @CreateTime: 2025-02-12  18:20
 * @Description: TODO
 */
public class QueryConverter {

    public static void main(String[] args) throws JsonProcessingException {
        String json = """
                {
                	"filters": [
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
                		},
                		{
                			"fieldName": "name",
                			"type": "EQ",
                			"value": "小红"
                		},
                		{
                			"fieldName": "name",
                			"expression": "小吕",
                			"isCaseSensitive": true,
                			"type": "MATCHES"
                		},
                		{
                			"fieldName": "name",
                			"values": [
                				"a",
                				"b"
                			],
                			"type": "IN"
                		}
                	],
                	"type": "And"
                }
                """;

        convertToSearchQuery(json);

        String string = "{\"filters\": [{\"fieldName\": \"name\",\"type\": \"EQ\",\t\"value\": \"小王\"},{\"fieldName\": \"age\",\"type\": \"EQ\",\"value\": 18}],\"type\": \"AND\"}";

//        String sqlWhereClause = convertToSqlWhereClause(json, true);
//        System.out.println("Generated WHERE clause: " + sqlWhereClause);
//
//        List<Object> values = convertToSqlWhereValue(json);
//        values.forEach(System.out::println);
    }

    @Data
    // 定义数据模型
    public static class Filter {
        List<Filter> filters;
        String fieldName;
        Object value;
        List<Object> values;
        String expression;
        Boolean isCaseSensitive;
        String type;
    }
    @Data
    // 定义根过滤器类
    public static class RootFilter {
        List<Filter> filters;
        String type;
    }

    private static String formatValue(Object value) {
        if (value instanceof String) {
            return "'" + value + "'";
        } else if (value instanceof Number) {
            return value.toString();
        } else {
            // 默认处理方式，假设其他类型也需要加引号
            return "'" + value + "'";
        }
    }

    private static String formatValuesList(List<Object> values) {
        return values.stream()
                .map(QueryConverter::formatValue)
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    public static String convertToSqlWhereClause(String json, boolean isShowVale){
        if(StrUtil.isEmpty(json)){
            return null;
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            RootFilter rootFilter = mapper.readValue(json, RootFilter.class);

            StringBuilder sqlWhereClause = new StringBuilder();
            buildSqlWhereClause(rootFilter.getFilters(), sqlWhereClause, rootFilter.getType(), isShowVale);

            return sqlWhereClause.toString();
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    public static List<Object> convertToSqlWhereValue(String json){
        if(StrUtil.isEmpty(json)){
            return null;
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            RootFilter rootFilter = mapper.readValue(json, RootFilter.class);
            List<Object> values = new ArrayList<>();
            buildSqlWhereValue(rootFilter.getFilters(), values);
            return values;
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 构建SQL WHERE子句值
     * @param filters 过滤器列表
     * @param value 值列表
     */
    public static void buildSqlWhereValue(List<Filter> filters, List<Object> value){
        for (Filter filter : filters) {
            if (filter.getFilters() != null && !filter.getFilters().isEmpty()) {
                buildSqlWhereValue(filter.getFilters(), value);
            } else {
                switch (filter.getType().toUpperCase()) {
                    case "IN":
                    case "NOTIN":
                        value.addAll(filter.getValues());
                        break;
                    case "MATCHES":
                        value.add(filter.getExpression());
                        break;
                    default:
                        value.add(filter.getValue());
                        break;
                }
            }
        }
    }

    /**
     * 构建SQL WHERE子句
     * @param filters      过滤器列表
     * @param whereClause  WHERE子句构建器
     * @param outerType    外层类型（AND或OR）
     * @param isShowVale   是否显示值
     */
    private static void buildSqlWhereClause(List<Filter> filters, StringBuilder whereClause, String outerType, boolean isShowVale) {
        for (int i = 0; i < filters.size(); i++) {
            if (i > 0) {
                whereClause.append(" ").append(outerType).append(" ");
            }
            Filter filter = filters.get(i);
            if (filter.getFilters() != null && !filter.getFilters().isEmpty()) {
                whereClause.append("(");
                buildSqlWhereClause(filter.getFilters(), whereClause, filter.getType(), isShowVale);
                whereClause.append(")");
            } else {
                switch (filter.getType().toUpperCase()) {
                    case "EQ":
                        whereClause.append(filter.getFieldName()).append(" = ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "NE":
                        whereClause.append(filter.getFieldName()).append(" != ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "GT":
                        whereClause.append(filter.getFieldName()).append(" > ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "LT":
                        whereClause.append(filter.getFieldName()).append(" < ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "GE":
                        whereClause.append(filter.getFieldName()).append(" >= ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "LE":
                        whereClause.append(filter.getFieldName()).append(" <= ").append(isShowVale ? formatValue(filter.getValue()) : "?");
                        break;
                    case "LIKE":
                        whereClause.append(filter.getFieldName()).append(" LIKE ").append(isShowVale ? formatValue("%" + filter.getValue() + "%") : "?");
                        break;
                    case "NOTLIKE":
                        whereClause.append(filter.getFieldName()).append(" NOT LIKE ").append(isShowVale ? formatValue("%" + filter.getValue() + "%") : "?");
                        break;
                    case "IN":
                        whereClause.append(filter.getFieldName()).append(" IN (");
                        if(isShowVale){
                            whereClause.append(formatValuesList(filter.getValues()));
                        }else{
                            whereClause.append("?,".repeat(filter.getValues().size()));
                            whereClause.deleteCharAt(whereClause.length() - 1);
                        }
                        whereClause.append(")");
                        break;
                    case "NOTIN":
                        whereClause.append(filter.getFieldName()).append(" NOT IN (");
                        if(isShowVale){
                            whereClause.append(formatValuesList(filter.getValues()));
                        }else{
                            whereClause.append("?,".repeat(filter.getValues().size()));
                            whereClause.deleteCharAt(whereClause.length() - 1);
                        }
                        whereClause.append(")");
                        break;
                    case "MATCHES":
                        whereClause.append(filter.getFieldName());
                        if (filter.getIsCaseSensitive() != null && filter.getIsCaseSensitive()) {
                            whereClause.append(" = ").append(isShowVale ? formatValue(filter.getExpression()) : "?");
                        } else {
                            whereClause.append(" = LOWER('").append(filter.getExpression()).append("')");
                        }
                        break;
                    default:
                        throw new IllegalArgumentException("Unsupported operator: " + filter.getType());
                }
            }
        }
    }

    /**
     * 将JSON查询转换为SearchQuery对象
     * @param json JSON格式的查询条件
     * @return SearchQuery对象
     */
    public static SearchQuery convertToSearchQuery(String json) {
        if (StrUtil.isEmpty(json)) {
            throw new IllegalArgumentException("JSON query cannot be empty");
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            RootFilter rootFilter = mapper.readValue(json, RootFilter.class);

            // 构建查询字符串
            StringBuilder queryString = new StringBuilder();
            buildManticoreQueryString(rootFilter.getFilters(), queryString, rootFilter.getType());

            System.out.println(queryString);

            // 创建SearchQuery对象
            SearchQuery searchQuery = new SearchQuery();
            // 根据Manticore Search API设置查询字符串
            // 注意：具体方法名可能需要根据实际API调整
             searchQuery.setQueryString(queryString.toString());

            return searchQuery;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse JSON query", e);
        }
    }

    /**
     * 构建适用于Manticore Search的查询字符串
     * @param filters 过滤器列表
     * @param queryString 查询字符串构建器
     * @param outerType 外层连接类型
     */
    private static void buildManticoreQueryString(List<Filter> filters, StringBuilder queryString, String outerType) {
        for (int i = 0; i < filters.size(); i++) {
            if (i > 0) {
                queryString.append(" ").append(outerType.toUpperCase()).append(" ");
            }

            Filter filter = filters.get(i);
            if (filter.getFilters() != null && !filter.getFilters().isEmpty()) {
                queryString.append("(");
                buildManticoreQueryString(filter.getFilters(), queryString, filter.getType());
                queryString.append(")");
            } else {
                // 构建单个条件
                buildSingleManticoreCondition(filter, queryString);
            }
        }
    }

    /**
     * 构建单个Manticore Search条件
     * @param filter 过滤器
     * @param queryString 查询字符串构建器
     */
    private static void buildSingleManticoreCondition(Filter filter, StringBuilder queryString) {
        switch (filter.getType().toUpperCase()) {
            case "EQ":
                queryString.append(filter.getFieldName())
                        .append("=")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "NE":
                queryString.append(filter.getFieldName())
                        .append("!=")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "GT":
                queryString.append(filter.getFieldName())
                        .append(">")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "LT":
                queryString.append(filter.getFieldName())
                        .append("<")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "GE":
                queryString.append(filter.getFieldName())
                        .append(">=")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "LE":
                queryString.append(filter.getFieldName())
                        .append("<=")
                        .append(formatManticoreValue(filter.getValue()));
                break;
            case "LIKE":
                queryString.append(filter.getFieldName())
                        .append(" LIKE ")
                        .append(formatManticoreValue("*" + filter.getValue() + "*"));
                break;
            case "NOTLIKE":
                queryString.append(filter.getFieldName())
                        .append(" NOT LIKE ")
                        .append(formatManticoreValue("*" + filter.getValue() + "*"));
                break;
            case "IN":
                queryString.append(filter.getFieldName())
                        .append(" IN (");
                for (int j = 0; j < filter.getValues().size(); j++) {
                    if (j > 0) queryString.append(",");
                    queryString.append(formatManticoreValue(filter.getValues().get(j)));
                }
                queryString.append(")");
                break;
            case "NOTIN":
                queryString.append(filter.getFieldName())
                        .append(" NOT IN (");
                for (int j = 0; j < filter.getValues().size(); j++) {
                    if (j > 0) queryString.append(",");
                    queryString.append(formatManticoreValue(filter.getValues().get(j)));
                }
                queryString.append(")");
                break;
            case "MATCHES":
                queryString.append(filter.getFieldName())
                        .append("=")
                        .append(formatManticoreValue(filter.getExpression()));
                break;
            default:
                throw new IllegalArgumentException("Unsupported operator: " + filter.getType());
        }
    }

    /**
     * 格式化Manticore Search值
     * @param value 值
     * @return 格式化后的字符串
     */
    private static String formatManticoreValue(Object value) {
        if (value instanceof String) {
            return "\"" + value + "\"";
        } else if (value instanceof Number) {
            return value.toString();
        } else {
            return "\"" + value + "\"";
        }
    }

    /**
     * 将JSON查询转换为Map形式的查询条件（用于equalsDef等方法）
     * @param json JSON查询
     * @return 查询条件Map
     */
    public static Map<String, Object> convertToQueryMap(String json) {
        if (StrUtil.isEmpty(json)) {
            return new HashMap<>();
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            RootFilter rootFilter = mapper.readValue(json, RootFilter.class);
            return processFiltersToMap(rootFilter.getFilters());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse JSON query", e);
        }
    }

    /**
     * 处理过滤器列表并转换为Map
     * @param filters 过滤器列表
     * @return 查询条件Map
     */
    private static Map<String, Object> processFiltersToMap(List<Filter> filters) {
        Map<String, Object> queryMap = new HashMap<>();

        for (Filter filter : filters) {
            if (filter.getFilters() != null && !filter.getFilters().isEmpty()) {
                // 递归处理嵌套过滤器
                Map<String, Object> nestedMap = processFiltersToMap(filter.getFilters());
                queryMap.putAll(nestedMap);
            } else {
                // 处理简单条件，这里只处理EQ类型的条件作为示例
                if ("EQ".equalsIgnoreCase(filter.getType())) {
                    queryMap.put(filter.getFieldName(), filter.getValue());
                }
                // 其他类型的条件可以根据需要添加处理逻辑
            }
        }

        return queryMap;
    }
}
