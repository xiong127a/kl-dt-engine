package com.zb.kl.service.knowledgeGraph;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.StopWatch;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.dto.knowledgeGraph.KGQueryParamsDto;
import com.zb.kl.kldtcommons.entity.dto.knowledgeGraph.KGDegreeControlDto;
import com.zb.kl.kldtcommons.entity.dto.knowledgeGraph.statistics.*;
import com.zb.kl.kldtcommons.entity.dto.knowledgeGraph.createSubGraph.*;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.AttributeVo;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtppp.entity.dto.NGQLQueryDto;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeCreateDto;
import com.zb.kl.kldtppp.graphdb.GraphDBOperations;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.resource.entity.DigitalTwinEntityService;
import com.zb.kl.kldtskeleton.skeleton.service.DigitalTwinSkeletonService;
import com.zb.kl.kldtskeleton.skeleton.service.KnowledgeGraphService;
import com.zb.kl.kldtskeleton.utils.*;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.persistence.ManticoreSearchClientService;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeGraphServiceImpl implements KnowledgeGraphService {

    @Resource
    private GraphDBOperations graphDBOperations;
    private final ThreadPoolExecutor poolExecutor = ThreadPoolUtil.createThreadPool("KnowledgeGraph");
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Autowired
    private NebulaGraphOperationService nebulaGraphOperationService;
    @Resource
    private ManticoreSearchClientService manticoreSearchClientService;
    @Resource
    private DigitalTwinSkeletonService digitalTwinSkeletonService;
    @Resource
    private YmlPropConfig ymlPropConfig;


    /**
     * @param startTime
     * @param endTime
     * @param queryType
     * @param queryContent
     * @param degreeControl
     * @param twinCodeAndProperties
     * @return
     */
    @Override
    public APIResponse<Object> queryKnowledgeGraph(String startTime, String endTime, String queryType, String queryContent, List<JSONObject> degreeControl, List<JSONObject> twinCodeAndProperties) {
        try {
            //查询边的数据量
            int edgeCount = graphDBOperations.getEdgeCount("knowledge_ENTITY_KnowledgeGraph", null);

            /**
             * 带时间的查询：
             * MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE 1==1  AND ((a.twin_entity_DT_2018262383.PROP_generalPropertyCode·Attr_jutishijian >= datetime('2022-09-24')) AND (a.twin_entity_DT_2018262383.PROP_generalPropertyCode·Attr_jutishijian <= datetime('2025-09-10'))) RETURN properties(a) as startTag,properties(b) as endTag,e
             */
            String ngql = "MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) ";

            /**********************************度数控制-START************************************************/
            StringBuilder degreeCondition = new StringBuilder();
            if (CollUtil.isNotEmpty(degreeControl)){
                for (JSONObject degreeControlObj : degreeControl) {
                    KGDegreeControlDto degreeControlDto = JSON.parseObject(degreeControlObj.toString(), KGDegreeControlDto.class);
                    //最小数据量
                    Integer minDataCount = degreeControlDto.getMinDataCount();
                    //最大数据量
                    Integer maxDataCount = degreeControlDto.getMaxDataCount();
                    //查询的最小度数
                    Integer minDegree = degreeControlDto.getMinDegree();
                    //判断edgeCount是否在minDataCount、maxDataCount之间,如果在则添加度数条件,停止后续判断
                    if (minDataCount != null && maxDataCount != null && minDegree != null
                            && edgeCount >= minDataCount && edgeCount <= maxDataCount ) {
                        degreeCondition.append(" WITH a, b, e,size((a)-[]-()) AS degree WHERE degree >= ").append(minDegree).append(" ");
                        break;
                    }
                }
            }

            if (degreeCondition.length() > 0){
                ngql += degreeCondition;
            }else{
                ngql += " WHERE 1==1 ";
            }
            /**********************************度数控制-END************************************************/

            /**********************************关系属性查询条件-START************************************************/
            //边关系属性查询条件,要区分精确还是模糊,默认为精确
            String relationQuery = " == \"" + queryContent + "\" ";;
            //符合条件的实体
            List<DigitalTwinEntity> entityList = null;
            //有搜索条件时
            if (StrUtil.isNotEmpty(startTime) || StrUtil.isNotEmpty(endTime) || StrUtil.isNotEmpty(queryContent)) {
                if ("1".equalsIgnoreCase(queryType)) {
                    //通过实体名精确查
                    entityList = digitalTwinEntityMapper.getAllEntityByTimeAndEntityName(startTime, endTime, queryContent);
                } else if ("2".equalsIgnoreCase(queryType)) {
                    //通过实体名模糊查
                    entityList = digitalTwinEntityMapper.getEntityListByTimeAndEntityNameFuzzy(startTime, endTime, queryContent);
                    relationQuery = " =~ \".*" + queryContent + ".*\" ";
                }
            }

            // 如果有实体code，则构建NGQL查询语句
            if (CollUtil.isNotEmpty(entityList)) {
                // 收集所有实体代码
                List<String> entityCodes = new ArrayList<>();
                for (DigitalTwinEntity digitalTwinEntity : entityList) {
                    entityCodes.add(digitalTwinEntity.getEntityCode());
                }
                StringBuilder entityCodesBuilder = new StringBuilder();
                entityCodesBuilder.append("[");
                for (int i = 0; i < entityCodes.size(); i++) {
                    entityCodesBuilder.append("\"").append(entityCodes.get(i)).append("\"");
                    if (i < entityCodes.size() - 1) {
                        entityCodesBuilder.append(", ");
                    }
                }
                entityCodesBuilder.append("]");

                String entityCodesStr = entityCodesBuilder.toString();

                ngql += " AND ( id(a) IN " + entityCodesStr +
                        " OR id(b) IN " + entityCodesStr;
                if (StrUtil.isNotEmpty(queryContent)){
                    ngql += " OR e.relationName " + relationQuery;
                }
                ngql += " ) ";
            }else{
                //只有queryContent时
                if (StrUtil.isNotEmpty(queryContent)){
                    ngql += " AND e.relationName " + relationQuery;
                }
            }
            /**********************************关系属性查询条件-END************************************************/

            /**********************************本体属性查询条件-START************************************************/
            StringBuilder entityCondition = new StringBuilder();
            if (CollUtil.isNotEmpty(twinCodeAndProperties)){
                entityCondition.append(" AND (");
                boolean firstTwin = true;
                for (JSONObject twinCodeAndPropertyObj : twinCodeAndProperties) {
                    TwinCodeAndPropertiesDto twinCodeAndProperty = JSON.parseObject(twinCodeAndPropertyObj.toString(), TwinCodeAndPropertiesDto.class);

                    String twinCode = twinCodeAndProperty.getTwinCode();
                    if (StrUtil.isEmpty(twinCode)){
                        continue;
                    }
                    List<EntityPropertyDto> properties = twinCodeAndProperty.getProperties();
                    if (CollUtil.isEmpty(properties)) {
                        continue;
                    }
                    //多个本体间是且的关系
                    if (!firstTwin) {
                        entityCondition.append(" AND ");
                    }
                    firstTwin = false;

                    entityCondition.append("(");
                    for (int i = 0; i < properties.size(); i++) {
                        EntityPropertyDto property = properties.get(i);
                        String propertyCode = property.getPropertyCode();
                        String condition = property.getCondition();
                        //属性值
                        List<String> propertyValues = property.getPropertyValues();
                        //多个属性值之间是或的关系
                        if (i > 0) {
                            entityCondition.append(" OR ");
                        }
                        entityCondition.append("a.twin_entity_").append(twinCode).append(".").append(propertyCode);
                        if ("IN".equalsIgnoreCase(condition)) {
                            entityCondition.append(" IN [");
                            for (int j = 0; j < propertyValues.size(); j++) {
                                if (j > 0) {
                                    entityCondition.append(", ");
                                }
                                String propertyValue = propertyValues.get(j);
                                //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                                if (NebulaUtil.isDateFormat(propertyValue)) {
                                    entityCondition.append("datetime('" + propertyValue + "')");
                                }else{
                                    entityCondition.append("'").append(propertyValue).append("'");
                                }
                            }
                            entityCondition.append("]");
                        } else {
                            // 其他条件处理
                            entityCondition.append(" ").append(condition).append(" ");
                            String propertyValue = propertyValues.get(0);
                            //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                            if (NebulaUtil.isDateFormat(propertyValue)) {
                                entityCondition.append("datetime('" + propertyValue + "')");
                            }else{
                                entityCondition.append(" '").append(propertyValue).append("'");
                            }

                        }
                    }
                    entityCondition.append(")");
                }
                entityCondition.append(")");
            }
            // 添加实体属性条件
            if (entityCondition.length() > 0) {
                ngql += entityCondition.toString();
            }
            /**********************************本体属性查询条件-END************************************************/

            /**
             * MATCH (a)-[e]-(b)双向匹配时要判断起点、终点方向
             */
            ngql += "  RETURN  " +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(a) ELSE properties(b) END  AS startTag," +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(b) ELSE properties(a) END  AS endTag," +
                    "  e; ";

            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            Response response = graphDBOperations.executeNGQL(request);
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("queryKnowledgeGraph异常,e={}", e);
            return APIResponse.failure(-1, "查询异常:" + e);
        }
    }

    /**
     * 查询全量知识图谱V2-查询增强版
     *
     * @param graphCode
     * @param queryType
     * @param queryContent
     * @param queryParams
     * @return
     */
    @Override
    public APIResponse<Object> queryKnowledgeGraphV2(String graphCode, String queryType, String queryContent, JSONObject queryParams) {
        try {

            if (StrUtil.isEmpty(graphCode)){
                return APIResponse.failure(-1, "图谱编码graphCode不能为空");
            }
            //EDGE表名
            String edgeName = "knowledge_" + graphCode;

            List<TwinCodeAndPropertiesDto> twinCodeAndProperties = null;
            List<KGDegreeControlDto> degreeControls = null;
            KGQueryParamsDto graphQueryParamsDto = null;
            Double minScore = null;
            if(queryParams != null){
                String queryParamsString = queryParams.toString();
                graphQueryParamsDto = JSON.parseObject(queryParamsString, KGQueryParamsDto.class);
                twinCodeAndProperties = graphQueryParamsDto.getTwinCodeAndProperties();
                degreeControls = graphQueryParamsDto.getDegreeControls();
                minScore = graphQueryParamsDto.getMinScore();
            }

            /**
             * 带时间的查询：
             * MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE 1==1  AND ((a.twin_entity_DT_2018262383.PROP_generalPropertyCode·Attr_jutishijian >= datetime('2022-09-24')) AND (a.twin_entity_DT_2018262383.PROP_generalPropertyCode·Attr_jutishijian <= datetime('2025-09-10'))) RETURN properties(a) as startTag,properties(b) as endTag,e
             */
            //String ngql = "MATCH (a)-[e:"+edgeName+"]-(b) WHERE 1==1 ";

            /**********************************度数控制-START************************************************/
            StringBuilder degreeConditionBuffer = new StringBuilder();
            if (CollUtil.isNotEmpty(degreeControls)){
                int degree = 1;
                /**
                 * "degreeControls": [//度数查询控制
                 *     {//0-10000条时显示>=1度的点
                 *         "minDataCount":0,
                 *         "maxDataCount":10000,
                 *         "minDegree":1
                 *     },
                 *     {//10000-20000条时显示>=2度的点
                 *         "minDataCount":10000,//
                 *         "maxDataCount":20000,
                 *         "minDegree":2
                 *     }
                 * ]
                 */
                //查询边的数据量
                int edgeCount = graphDBOperations.getEdgeCount(edgeName, null);
                for (KGDegreeControlDto degreeControlDto : degreeControls) {
                    //最小数据量
                    Integer minDataCount = degreeControlDto.getMinDataCount();
                    //最大数据量
                    Integer maxDataCount = degreeControlDto.getMaxDataCount();
                    //查询的最小度数
                    Integer minDegree = degreeControlDto.getMinDegree();
                    //判断edgeCount是否在minDataCount、maxDataCount之间,如果在则添加度数条件,停止后续判断
                    if (minDataCount != null && maxDataCount != null && minDegree != null
                            && edgeCount >= minDataCount && edgeCount <= maxDataCount ) {
                        //设置了最小、最大数据量范围时
                        degree = minDegree;
                        break;
                    }else if(minDataCount != null && maxDataCount == null && minDegree != null
                            && edgeCount >= minDataCount){
                        //只设置了最小数据量时
                        degree = minDegree;
                        break;
                    } else if (minDataCount == null && maxDataCount == null && minDegree != null) {
                        /** 只有一个元素时,不判断数据量,直接控制全量数据的度数,如：
                         * "degreeControls": [//度数查询控制,只传一个元素的minDegree
                         *     {"minDegree":2}
                         * ]
                         */
                        degree = minDegree;
                        break;
                    }
                }
                //有度数时使用多match查询,先过滤度数再过滤其它条件
                degreeConditionBuffer.append("MATCH (a)-[e:").append(edgeName).append("]-(b) WITH a, count(e) AS degree ")
                        .append(" WHERE degree >= ").append(degree).append(" ");
            }
            /**********************************度数控制-END************************************************/

            /**********************************实体名、关系名查询条件-START************************************************/
            //边关系属性查询条件,要区分精确还是模糊,默认为精确
            String relationQuery = " == \"" + queryContent + "\" ";;
            //符合条件的实体
            List<DigitalTwinEntity> entityList = null;
            //有搜索条件时,最终筛选的实体code
            List<String> entityCodes = new ArrayList<>();
            if (StrUtil.isNotEmpty(queryContent)) {
                if ("1".equalsIgnoreCase(queryType)) {
                    //通过实体名精确查
                    entityList = digitalTwinEntityMapper.getAllEntityByTimeAndEntityName(null, null, queryContent);
                    // 查询出的实体code
                    for (DigitalTwinEntity digitalTwinEntity : entityList) {
                        entityCodes.add(digitalTwinEntity.getEntityCode());
                    }
                } else if ("2".equalsIgnoreCase(queryType)) {
                    //通过实体名、关系名模糊查
                    entityList = digitalTwinEntityMapper.getEntityListByTimeAndEntityNameFuzzy(null, null, queryContent);
                    relationQuery = " =~ \".*" + queryContent + ".*\" ";
                    // 查询出的实体code
                    for (DigitalTwinEntity digitalTwinEntity : entityList) {
                        entityCodes.add(digitalTwinEntity.getEntityCode());
                    }
                }else if ("3".equalsIgnoreCase(queryType)) {
                    //通过实体相似度查,使用向量库+重排模型实现
                    APIResponse response = this.getEntityFromVectorDBAndRerank(100, queryContent, minScore, null);
                    if (response.getCode() != APIResponse.success().getCode()){
                        return APIResponse.failure(-1, "查询相似实体失败："+response.getMessage());
                    }
                    Object dataObj = response.getData();
                    if (dataObj != null){
                        // 从response中提取entityCode放到entityCodes中
                        List<com.alibaba.fastjson.JSONObject> entityJsonObjList = (List) dataObj;
                        for (com.alibaba.fastjson.JSONObject jsonObject : entityJsonObjList) {
                            if (jsonObject.containsKey("document")) {
                                com.alibaba.fastjson.JSONObject document = jsonObject.getJSONObject("document");
                                if (document.containsKey("text")) {
                                    String text = document.getString("text");
                                    // 解析text中的JSON字符串
                                    JSONObject textJson = new JSONObject(text);
                                    if (textJson.has("entityCode")) {
                                        entityCodes.add(textJson.getString("entityCode"));
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 如果有实体code，则构建实体查询语句
            StringBuffer entityConditionBuffer = new StringBuffer();
            if (CollUtil.isNotEmpty(entityCodes)) {
                // 收集所有实体代码
                /*List<String> entityCodes = new ArrayList<>();
                for (DigitalTwinEntity digitalTwinEntity : entityList) {
                    entityCodes.add(digitalTwinEntity.getEntityCode());
                }*/
                StringBuilder entityCodesBuilder = new StringBuilder();
                entityCodesBuilder.append("[");
                for (int i = 0; i < entityCodes.size(); i++) {
                    entityCodesBuilder.append("\"").append(entityCodes.get(i)).append("\"");
                    if (i < entityCodes.size() - 1) {
                        entityCodesBuilder.append(", ");
                    }
                }
                entityCodesBuilder.append("]");

                String entityCodesStr = entityCodesBuilder.toString();

                entityConditionBuffer.append(" AND ( id(a) IN ").append(entityCodesStr).append(" OR id(b) IN ").append(entityCodesStr);
                if (StrUtil.isNotEmpty(queryContent)){
                    //ngql += " OR e.relationName " + relationQuery;
                    entityConditionBuffer.append(" OR e.relationName ").append(relationQuery);
                }
                entityConditionBuffer.append(" ) ");
            }else{
                //没有查到实体时,只过滤关系
                if (StrUtil.isNotEmpty(queryContent)){
                    entityConditionBuffer.append(" AND e.relationName ").append(relationQuery);
                }
            }
            /**********************************实体名、关系名查询条件-END************************************************/

            /**********************************本体属性查询条件-START************************************************/
            //组装本体和属性查询条件
            StringBuilder twinCodeAndPropertiesConditionBuffer = new StringBuilder();
            if (twinCodeAndProperties != null){
                twinCodeAndPropertiesConditionBuffer = createTwinCodeAndPropertiesCondition(graphQueryParamsDto.getTwinCodeAndProperties());
            }
            // 添加实体属性条件
            /*if (twinCodeAndPropertiesCondition.length() > 0) {
                ngql += twinCodeAndPropertiesCondition.toString();
            }*/
            /**********************************本体属性查询条件-END************************************************/

            //最终的ngql
            String ngql = "";
            if(degreeConditionBuffer.length() > 0){
                //度数控制不为空时,使用双match先过滤度数
                ngql += degreeConditionBuffer.toString();
            }
            if (entityConditionBuffer.length() > 0 || twinCodeAndPropertiesConditionBuffer.length() > 0){
                //有查询条件时双向查
                ngql += "MATCH (a)-[e:"+edgeName+"]-(b) WHERE 1==1 " + entityConditionBuffer.toString() + twinCodeAndPropertiesConditionBuffer.toString();
            }else{
                //没有查询条件时指定方向,这样不会双向查导致产生双份数据
                ngql += "MATCH (a)-[e:"+edgeName+"]->(b) ";
            }

            ngql += "  RETURN  " +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(a) ELSE properties(b) END  AS startTag," +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(b) ELSE properties(a) END  AS endTag," +
                    "  e; ";
            log.info("生成查询子图的nGQL={}", ngql);

            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            Response response = graphDBOperations.executeNGQL(request);
            if (response.getCode() != Response.success().getCode()){
                return APIResponse.failure(-1, "查询异常:" + response.getMessage());
            }
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("queryKnowledgeGraph异常,e={}", e);
            return APIResponse.failure(-1, "查询异常:" + e);
        }
    }

    /**
     * 创建子图
     *
     * @param organizationId
     * @param sourceGraphCode
     * @param subGraphCode
     * @param subGraphName
     * @param subGraphDesc
     * @param notifyURL
     * @param queryParams
     * @return
     */
    @Override
    public APIResponse<Object> createSubKnowledgeGraph(String abilityCode, String organizationId, String sourceGraphCode, String subGraphCode,
                                                       String subGraphName, String subGraphDesc, String notifyURL, JSONObject queryParams){
        try {
            if (StrUtil.isEmpty(abilityCode)){
                return APIResponse.failure(-1, "能力中心code不能为空");
            }
            //subGraphCode必须以ENTITY_开头
            if (!subGraphCode.startsWith("ENTITY_")){
                return APIResponse.failure(-1, "子图编码subGraphCode必须以ENTITY_开头");
            }
            if (queryParams == null){
                return APIResponse.failure(-1, "查询条件不能为空");
            }

            //全量图谱编码,有值时取入参,没有时默认ENTITY_KnowledgeGraph
            String organizationEntityCode = "ENTITY_KnowledgeGraph";
            if (StrUtil.isNotEmpty(sourceGraphCode)){
                organizationEntityCode = sourceGraphCode;
            }

            /**
             * 组装本体、属性条件
             *
             *
             */
            //将JSONObject转为实体CreateSubGraphParamsDto
            String queryParamsString = queryParams.toString();
            CreateSubGraphParamsDto createSubGraphParamsDto = JSON.parseObject(queryParamsString, CreateSubGraphParamsDto.class);

            if (CollUtil.isEmpty(createSubGraphParamsDto.getTwinCodeAndProperties()) && CollUtil.isEmpty(createSubGraphParamsDto.getRelations())){
                return APIResponse.failure(-1, "请至少提供本体和属性条件或者关系条件");
            }

            //组装本体和属性查询条件
            StringBuilder twinCodeAndPropertiesCondition = createTwinCodeAndPropertiesCondition(createSubGraphParamsDto.getTwinCodeAndProperties());

            //组装关系查询条件
            StringBuilder relationCondition = createRelationCondition(createSubGraphParamsDto.getRelations());

            //查询knowledge_ENTITY_KnowledgeGraph的字段有哪些,动态生成字段
            KnowledgeGraphEdgeCreateDto request = new KnowledgeGraphEdgeCreateDto();
            request.setOrganizationEntityCode(organizationEntityCode);
            List<String> columnCodeList = nebulaGraphOperationService.getKnowledgeGraphEdgeColumnCodes(request);
            log.info("全量知识图谱中字段有:{}", JSON.toJSON(columnCodeList));

            String ngql = "MATCH (a)-[e:knowledge_"+organizationEntityCode+"]-(b) WHERE 1==1 ";
            // 添加实体属性条件
            if (twinCodeAndPropertiesCondition.length() > 0) {
                ngql += twinCodeAndPropertiesCondition.toString();
            }

            // 添加关系属性条件
            if (relationCondition.length() > 0) {
                ngql += relationCondition.toString();
            }
            
            // 动态生成插入子图的nGQL字段部分
            StringBuilder fieldBuilder = new StringBuilder();
            StringBuilder valueBuilder = new StringBuilder();
            if (CollUtil.isNotEmpty(columnCodeList)) {
                for (int i = 0; i < columnCodeList.size(); i++) {
                    if (i > 0) {
                        fieldBuilder.append(",");
                    }
                    fieldBuilder.append(columnCodeList.get(i));
                    //最后一个元素
                    if (i == columnCodeList.size() - 1){
                        valueBuilder.append("'\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") ");
                    }else{//其它元素
                        valueBuilder.append(" '\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") + '\", ' +\n");
                    }
                }
            }

            // 动态字段接拼：生成插入子图的nGQL, 子图名为: knowledge_【子图实体code】
            ngql += " RETURN DISTINCT e";

            /**
             * 最终生成的nGQL格式为:
             * MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE e.relationName =~ '.*属于.*' RETURN DISTINCT e
             */
            log.info("createSubKnowledgeGraph-生成查询全量图谱的nGQL={}", ngql);
            NGQLQueryDto ngqlQueryDto = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":100000,"msg":"请求成功！","data":[{"latencyInUs":20034,"spaceName":"kl_ability_center","data":[{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType,REF_guanxileixing,REF_xianxingyinxing) VALUES \"ENTITY_zhongguo055xingquzhujianqianchuduimahaixia\"->\"ENTITY_meiriaoduikangbei2024donghaiduan\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]},{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_2024nian7yueyinduduizhongguogangtiezhengsho\"->\"ENTITY_2024nian8yuezhongyinjuxingdi22cibianjingshi\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]}],"columns":["insertNgql"],"errors":{"code":0}}]}
            Response response = graphDBOperations.executeNGQL(ngqlQueryDto);
            if (Response.success().getCode() == response.getCode()){
                // 处理返回的row数据,response.getData()=[{"latencyInUs":11791,"spaceName":"kl_ability_center","data":[],"columns":["insertNgql"],"errors":{"code":0}}]
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                if (CollUtil.isNotEmpty(dataList) && dataList.size() == 1){
                    if (CollUtil.isEmpty(dataList.get(0).getData())){
                        log.info("createSubKnowledgeGraph-执行ngql={}没有符合条件的数据,不构建子图", ngql);
                        return APIResponse.success(-1, "没有符合条件的数据,不构建子图");
                    }
                }

                //创建子图组织实体
                String subGraphId = createSubGraphEntity(abilityCode, organizationId, subGraphCode, subGraphName, subGraphDesc);
                if (subGraphId == null){
                    return APIResponse.failure(-1, "创建子图组织实体失败");
                }
                //抽取生成子图,此部分比较慢,开线程处理
                Future<?> future = poolExecutor.submit(() -> {
                    log.info("createSubKnowledgeGraph-开始抽取子图,子图实体code={}", subGraphCode);
                    StopWatch stopWatch = new StopWatch();
                    stopWatch.start();
                    extractSubGraph(organizationId, subGraphCode, subGraphId, subGraphName, subGraphDesc, notifyURL, dataList);
                    stopWatch.stop();
                    log.info("createSubKnowledgeGraph-结束抽取子图,子图实体code={},耗时={}ms", subGraphCode, stopWatch.getTotal(TimeUnit.MILLISECONDS));
                });
                //将生成的子图id返回给前端
                return APIResponse.success(0, "data中为生成的子图实体id", subGraphId);
            }else{
                return APIResponse.failure(-1, "生成子图失败：" + response.getMessage());
            }
        } catch (Exception e) {
            log.error("createSubKnowledgeGraph异常,e={}", e);
            return APIResponse.failure(-1, "生成子图异常,e=" + e);
        }
    }

    /**
     * 本体和属性查询条件
     * @param createSubGraphParamsDto
     * @return
     */
    private StringBuilder createTwinCodeAndPropertiesCondition(List<TwinCodeAndPropertiesDto> twinCodeAndPropertiesDtoList) {
        StringBuilder twinCodeAndPropertiesCondition = new StringBuilder();
        if (CollUtil.isNotEmpty(twinCodeAndPropertiesDtoList)){
            twinCodeAndPropertiesCondition.append(" AND (");
            boolean firstTwin = true;
            //本体间查询条件
            for (TwinCodeAndPropertiesDto twinCodeAndProperty : twinCodeAndPropertiesDtoList) {
                String twinCode = twinCodeAndProperty.getTwinCode();
                if (StrUtil.isEmpty(twinCode)){
                    continue;
                }
                List<EntityPropertyDto> properties = twinCodeAndProperty.getProperties();
                if (CollUtil.isEmpty(properties)) {
                    continue;
                }
                //逻辑操作符:AND、OR,本体间默认为AND
                if (!firstTwin) {
                    twinCodeAndPropertiesCondition.append(" ").append(twinCodeAndProperty.getLogicOperator()).append(" ");
                }
                firstTwin = false;

                twinCodeAndPropertiesCondition.append("(");
                //本体属性条件
                for (int i = 0; i < properties.size(); i++) {
                    EntityPropertyDto property = properties.get(i);
                    String propertyCode = property.getPropertyCode();
                    String condition = property.getCondition();
                    //属性值
                    List<String> propertyValues = property.getPropertyValues();

                    if (i > 0) {
                        //逻辑操作符:AND、OR,属性间默认为OR
                        twinCodeAndPropertiesCondition.append(" ").append(property.getLogicOperator()).append(" ");
                    }
                    //tag和字段名,如：a.twin_entity_DT_176331319.PROP_generalPropertyCode·Attr_suoshulingyu
                    String tagAndPropName = "a.twin_entity_" + twinCode + "." + propertyCode;
                    if ("IN".equalsIgnoreCase(condition)) {
                        twinCodeAndPropertiesCondition.append(tagAndPropName);
                        twinCodeAndPropertiesCondition.append(" IN [");
                        for (int j = 0; j < propertyValues.size(); j++) {
                            if (j > 0) {
                                twinCodeAndPropertiesCondition.append(", ");
                            }
                            String propertyValue = propertyValues.get(j);
                            //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                            if (NebulaUtil.isDateFormat(propertyValue)) {
                                twinCodeAndPropertiesCondition.append("datetime('" + propertyValue + "')");
                            }else{
                                twinCodeAndPropertiesCondition.append("'").append(propertyValue).append("'");
                            }
                        }
                        twinCodeAndPropertiesCondition.append("]");
                    }else if ("LIKE".equalsIgnoreCase(condition)) {
                        /**
                         * 模糊查询,可传多个值,使用OR接拼,组装成下面结构
                         * (a.twin_entity_DT_176331319.PROP_generalPropertyCode·Attr_suoshulingyu =~ '.*军.*'
                         * OR a.twin_entity_DT_176331319.PROP_generalPropertyCode·Attr_suoshulingyu =~ '.*政.*'
                         * )
                         *
                         */
                        if (CollUtil.isNotEmpty(propertyValues)){
                            twinCodeAndPropertiesCondition.append(" ( ");
                            condition = " =~ ";
                            for (int j = 0; j < propertyValues.size(); j++) {
                                if (j > 0) {
                                    twinCodeAndPropertiesCondition.append(" OR ");
                                }
                                twinCodeAndPropertiesCondition.append(tagAndPropName);
                                twinCodeAndPropertiesCondition.append(condition);
                                String propertyValue = propertyValues.get(j);
                                twinCodeAndPropertiesCondition.append(" '.*").append(propertyValue).append(".*'");
                            }
                            twinCodeAndPropertiesCondition.append(" ) ");
                        }
                    } else {
                        twinCodeAndPropertiesCondition.append(tagAndPropName);
                        //其它条件:=、<=、<、>、<=、>=
                        if("=".equals(condition.trim())){
                            condition = "==";
                        }
                        twinCodeAndPropertiesCondition.append(" ").append(condition).append(" ");
                        // 其他条件处理
                        String propertyValue = propertyValues.get(0);
                        //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                        if (NebulaUtil.isDateFormat(propertyValue)) {
                            twinCodeAndPropertiesCondition.append("datetime('" + propertyValue + "')");
                        }else{
                            twinCodeAndPropertiesCondition.append(" '").append(propertyValue).append("'");
                        }
                    }
                }
                twinCodeAndPropertiesCondition.append(")");
            }
            twinCodeAndPropertiesCondition.append(")");
        }
        return twinCodeAndPropertiesCondition;
    }

    /**
     * 创建关系查询条件
     * @param createSubGraphParamsDto
     * @return
     */
    private StringBuilder createRelationCondition(List<RelationPropertyCodeAndValueDto> relations) {
        StringBuilder relationCondition = new StringBuilder();
        if (CollUtil.isNotEmpty(relations)){
            relationCondition.append(" AND (");
            for (int i = 0; i < relations.size(); i++) {
                if (i > 0) {
                    //一个关系的多个值之间是或
                    relationCondition.append(" OR ");
                }
                RelationPropertyCodeAndValueDto relation = relations.get(i);

                /**
                 * 关系属性和关系值,接拼成下面的格式
                 * 单个值：AND e.relationName == '对抗'
                 * 多个值：AND e.relationName IN ['对抗', '协同']
                 */
                String relationPropertyCode = relation.getRelationPropertyCode();
                String condition = relation.getCondition();
                List<String> relationPropertyValues = relation.getRelationPropertyValues();
                //编码、条件和值都不为空时才组合条件
                if (StrUtil.isNotEmpty(relationPropertyCode) && StrUtil.isNotEmpty(condition) && CollUtil.isNotEmpty(relationPropertyValues)){
                    relationCondition.append("e.").append(relationPropertyCode);
                    if ("IN".equalsIgnoreCase(condition)) {
                        relationCondition.append(" IN [");
                        for (int j = 0; j < relationPropertyValues.size(); j++) {
                            if (j > 0) {
                                relationCondition.append(", ");
                            }
                            String relationPropertyValue = relationPropertyValues.get(j);
                            //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                            if (NebulaUtil.isDateFormat(relationPropertyValue)) {
                                relationCondition.append("datetime('" + relationPropertyValue + "')");
                            }else{
                                relationCondition.append("\"").append(relationPropertyValue).append("\"");
                            }
                        }
                        relationCondition.append("]");
                    }else{
                        if("=".equals(condition.trim())){
                            condition = "==";
                        }
                        relationCondition.append(" ").append(condition).append(" ");
                        String relationPropertyValue = relationPropertyValues.get(0);
                        //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                        if (NebulaUtil.isDateFormat(relationPropertyValue)) {
                            relationCondition.append("datetime('" + relationPropertyValue + "')");
                        }else{
                            relationCondition.append(" \"").append(relationPropertyValue).append("\"");
                        }
                    }
                }
            }
            relationCondition.append(")");
        }
        return relationCondition;
    }

    /**
     * 创建知识图谱子图-复制实体(物化子图)
     *
     * @param sourceGraphCode
     * @param subGraphCode
     * @param subGraphName
     * @param subGraphDesc
     * @param notifyURL
     * @param queryParams
     * @return
     */
    @Override
    public APIResponse<Object> createSubKnowledgeGraphByCopyEntities(String sourceGraphCode, String subGraphCode, String subGraphName, String subGraphDesc, String notifyURL, JSONObject queryParams) {
        try {
            String abilityCode = ThreadLocalUtil.getAbilityCode();
            if (StrUtil.isEmpty(abilityCode)){
                return APIResponse.failure(-1, "能力中心code不能为空");
            }
            if (StrUtil.isEmpty(sourceGraphCode)){
                return APIResponse.failure(-1, "sourceGraphCode不能为空");
            }
            //subGraphCode必须以ENTITY_开头
            if (!subGraphCode.startsWith("ENTITY_")){
                return APIResponse.failure(-1, "子图编码subGraphCode必须以ENTITY_开头");
            }
            if (queryParams == null){
                return APIResponse.failure(-1, "查询条件不能为空");
            }

            String entityCode = ThreadLocalUtil.getEntityCode();
            //当前的组织实体
            DigitalTwinEntity orgEntity = digitalTwinEntityMapper.queryEntityByCode(entityCode);
            String organizationId = orgEntity.getId();

            //将JSONObject转为实体CreateSubGraphParamsDto
            String queryParamsString = queryParams.toString();
            CreateSubGraphParamsDto createSubGraphParamsDto = JSON.parseObject(queryParamsString, CreateSubGraphParamsDto.class);

            if (CollUtil.isEmpty(createSubGraphParamsDto.getTwinCodeAndProperties()) && CollUtil.isEmpty(createSubGraphParamsDto.getRelations())){
                return APIResponse.failure(-1, "请至少提供本体和属性条件或者关系条件");
            }

            //组装本体和属性查询条件
            StringBuilder twinCodeAndPropertiesCondition = createTwinCodeAndPropertiesCondition(createSubGraphParamsDto.getTwinCodeAndProperties());

            //组装关系查询条件
            StringBuilder relationCondition = createRelationCondition(createSubGraphParamsDto.getRelations());

            //查询knowledge_ENTITY_KnowledgeGraph的字段有哪些,动态生成字段
            KnowledgeGraphEdgeCreateDto request = new KnowledgeGraphEdgeCreateDto();
            request.setOrganizationEntityCode(sourceGraphCode);
            List<String> columnCodeList = nebulaGraphOperationService.getKnowledgeGraphEdgeColumnCodes(request);
            log.info("全量知识图谱中字段有:{}", JSON.toJSON(columnCodeList));

            String ngql = "MATCH (a)-[e:knowledge_"+sourceGraphCode+"]-(b) WHERE 1==1 ";
            // 添加实体属性条件
            if (twinCodeAndPropertiesCondition.length() > 0) {
                ngql += twinCodeAndPropertiesCondition.toString();
            }

            // 添加关系属性条件
            if (relationCondition.length() > 0) {
                ngql += relationCondition.toString();
            }

            // 动态生成插入子图的nGQL字段部分
            StringBuilder fieldBuilder = new StringBuilder();
            StringBuilder valueBuilder = new StringBuilder();
            if (CollUtil.isNotEmpty(columnCodeList)) {
                for (int i = 0; i < columnCodeList.size(); i++) {
                    if (i > 0) {
                        fieldBuilder.append(",");
                    }
                    fieldBuilder.append(columnCodeList.get(i));
                    //最后一个元素
                    if (i == columnCodeList.size() - 1){
                        valueBuilder.append("'\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") ");
                    }else{//其它元素
                        valueBuilder.append(" '\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") + '\", ' +\n");
                    }
                }
            }

            // 动态字段接拼：生成插入子图的nGQL, 子图名为: knowledge_【子图实体code】
            ngql += " RETURN DISTINCT e";

            /**
             * 最终生成的nGQL格式为:
             * MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE e.relationName =~ '.*属于.*' RETURN DISTINCT e
             */
            log.info("createSubKnowledgeGraph-生成查询全量图谱的nGQL={}", ngql);
            NGQLQueryDto ngqlQueryDto = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":100000,"msg":"请求成功！","data":[{"latencyInUs":20034,"spaceName":"kl_ability_center","data":[{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType,REF_guanxileixing,REF_xianxingyinxing) VALUES \"ENTITY_zhongguo055xingquzhujianqianchuduimahaixia\"->\"ENTITY_meiriaoduikangbei2024donghaiduan\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]},{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_2024nian7yueyinduduizhongguogangtiezhengsho\"->\"ENTITY_2024nian8yuezhongyinjuxingdi22cibianjingshi\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]}],"columns":["insertNgql"],"errors":{"code":0}}]}
            Response response = graphDBOperations.executeNGQL(ngqlQueryDto);
            if (Response.success().getCode() == response.getCode()){
                // 处理返回的row数据,response.getData()=[{"latencyInUs":6158,"spaceName":"kl_ability_center","data":[{"meta":["{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_e4f0314642dc36559ae513c23cb6cdf7\",\"src\":\"ENTITY_59ef3e115c553aeb8a2df75b71058562\",\"type\":-3798,\"name\":\"knowledge_ENTITY_KnowledgeGraph_yjh\",\"ranking\":0}}"],"row":["{\"relationCode\":\"NULL\",\"abilityCode\":\"NULL\",\"REF_xianxingyinxing\":\"NULL\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"NULL\",\"relationName\":\"测试\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]}],"totalNum":0,"columns":["e"],"errors":{"code":0}}]
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                if (CollUtil.isNotEmpty(dataList) && dataList.size() == 1){
                    if (CollUtil.isEmpty(dataList.get(0).getData())){
                        log.info("createSubKnowledgeGraph-执行ngql={}没有符合条件的数据,不构建子图", ngql);
                        return APIResponse.success(-1, "没有符合条件的数据,不构建子图");
                    }
                }

                //创建子图组织实体
                String subGraphId = createSubGraphEntity(abilityCode, organizationId, subGraphCode, subGraphName, subGraphDesc);
                if (subGraphId == null){
                    return APIResponse.failure(-1, "创建子图组织实体失败");
                }
                //抽取生成子图,此部分比较慢,开线程处理
                Future<?> future = poolExecutor.submit(() -> {
                    log.info("createSubKnowledgeGraph-开始抽取子图,子图实体code={}", subGraphCode);
                    StopWatch stopWatch = new StopWatch();
                    stopWatch.start();
                    extractSubGraphByCopyEntities(organizationId, subGraphCode, subGraphId, subGraphName, subGraphDesc, notifyURL, dataList);
                    stopWatch.stop();
                    log.info("createSubKnowledgeGraph-结束抽取子图,子图实体code={},耗时={}ms", subGraphCode, stopWatch.getTotal(TimeUnit.MILLISECONDS));
                });
                //将生成的子图id返回给前端
                return APIResponse.success(0, "data中为生成的子图实体id", subGraphId);

            }else{
                return APIResponse.failure(-1, "生成子图失败：" + response.getData());
            }
        } catch (Exception e) {
            log.error("createSubKnowledgeGraph异常,e={}", e);
            return APIResponse.failure(-1, "生成子图异常,e=" + e);
        }
    }

    /**
     * 查询子图
     * @param graphCode
     * @param queryContent
     * @param twinCodeAndProperties
     * @return
     */
    @Override
    public APIResponse<Object> querySubKnowledgeGraph(String graphCode, String queryContent, List<JSONObject> twinCodeAndProperties) {
        try {
            if (StrUtil.isEmpty(graphCode)){
                return APIResponse.failure(-1, "子图编码graphCode不能为空");
            }
            if (twinCodeAndProperties == null){
                return APIResponse.failure(-1, "查询条件twinCodeAndProperties不能为空");
            }

            //EDGE表名
            String edgeName = "knowledge_" + graphCode;
            //String ngql = "MATCH (a)-[e:"+edgeName+"]-(b) WHERE 1==1 ";

            //关键词查实体名
            StringBuffer queryContentBuffer = new StringBuffer();
            if (StrUtil.isNotEmpty(queryContent)){
                //通过实体名模糊查
                List<DigitalTwinEntity> entityList = digitalTwinEntityMapper.getEntityListByTimeAndEntityNameFuzzy(null, null, queryContent);
                // 如果有实体code，则构建NGQL查询语句
                if (CollUtil.isNotEmpty(entityList)) {
                    // 收集所有实体代码
                    List<String> entityCodes = new ArrayList<>();
                    for (DigitalTwinEntity digitalTwinEntity : entityList) {
                        entityCodes.add(digitalTwinEntity.getEntityCode());
                    }
                    StringBuilder entityCodesBuilder = new StringBuilder();
                    entityCodesBuilder.append("[");
                    for (int i = 0; i < entityCodes.size(); i++) {
                        entityCodesBuilder.append("\"").append(entityCodes.get(i)).append("\"");
                        if (i < entityCodes.size() - 1) {
                            entityCodesBuilder.append(", ");
                        }
                    }
                    entityCodesBuilder.append("]");

                    String entityCodesStr = entityCodesBuilder.toString();

                    queryContentBuffer.append(" AND (id(a) IN ").append(entityCodesStr).append(" OR id(b) IN ").append(entityCodesStr)
                            .append(" OR e.relationName =~ \".*").append(queryContent).append(".*\" )");
                }else{
                    queryContentBuffer.append(" AND e.relationName =~ \".*").append(queryContent).append(".*\" ");
                }
            }

            StringBuilder twinCodeAndPropertiesCondition = new StringBuilder();
            if (CollUtil.isNotEmpty(twinCodeAndProperties)){
                twinCodeAndPropertiesCondition.append(" AND (");
                boolean firstTwin = true;
                for (JSONObject twinCodeAndPropertyObj : twinCodeAndProperties) {
                    TwinCodeAndPropertiesDto twinCodeAndProperty = JSON.parseObject(twinCodeAndPropertyObj.toString(), TwinCodeAndPropertiesDto.class);

                    String twinCode = twinCodeAndProperty.getTwinCode();
                    if (StrUtil.isEmpty(twinCode)){
                        continue;
                    }
                    List<EntityPropertyDto> properties = twinCodeAndProperty.getProperties();
                    if (CollUtil.isEmpty(properties)) {
                        continue;
                    }
                    //多个本体间是且的关系
                    if (!firstTwin) {
                        twinCodeAndPropertiesCondition.append(" AND ");
                    }
                    firstTwin = false;

                    twinCodeAndPropertiesCondition.append("(");
                    for (int i = 0; i < properties.size(); i++) {
                        EntityPropertyDto property = properties.get(i);
                        String propertyCode = property.getPropertyCode();
                        String condition = property.getCondition();
                        //属性值
                        List<String> propertyValues = property.getPropertyValues();
                        //多个属性值之间是或的关系
                        if (i > 0) {
                            twinCodeAndPropertiesCondition.append(" OR ");
                        }
                        twinCodeAndPropertiesCondition.append("a.twin_entity_").append(twinCode).append(".").append(propertyCode);
                        if ("IN".equalsIgnoreCase(condition)) {
                            twinCodeAndPropertiesCondition.append(" IN [");
                            for (int j = 0; j < propertyValues.size(); j++) {
                                if (j > 0) {
                                    twinCodeAndPropertiesCondition.append(", ");
                                }
                                String relationPropertyValue = propertyValues.get(j);
                                //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                                if (NebulaUtil.isDateFormat(relationPropertyValue)) {
                                    twinCodeAndPropertiesCondition.append("datetime('" + relationPropertyValue + "')");
                                }else{
                                    twinCodeAndPropertiesCondition.append("'").append(relationPropertyValue).append("'");
                                }
                            }
                            twinCodeAndPropertiesCondition.append("]");
                        } else {
                            // 其他条件处理
                            twinCodeAndPropertiesCondition.append(" ").append(condition).append(" ");
                            String relationPropertyValue = propertyValues.get(0);
                            //判断propertyValues.get(j)是否是时间格式，是的话加上datetime转为datetime('2022-09-10')格式
                            if (NebulaUtil.isDateFormat(relationPropertyValue)) {
                                twinCodeAndPropertiesCondition.append("datetime('" + relationPropertyValue + "')");
                            }else{
                                twinCodeAndPropertiesCondition.append(" '").append(relationPropertyValue).append("'");
                            }
                        }
                    }
                    twinCodeAndPropertiesCondition.append(")");
                }
                twinCodeAndPropertiesCondition.append(")");
            }
            //最终的ngql
            String ngql = "";
            if (queryContentBuffer.length() > 0 || twinCodeAndPropertiesCondition.length() > 0){
                //有查询条件时双向查
                ngql = "MATCH (a)-[e:"+edgeName+"]-(b) WHERE 1==1 " + queryContentBuffer.toString() + twinCodeAndPropertiesCondition.toString();
            }else{
                //没有查询条件时指定方向,这样不会双向查导致产生双份数据
                ngql = "MATCH (a)-[e:"+edgeName+"]->(b) ";
            }

            /**
             * MATCH (a)-[e]-(b)双向匹配时要判断起点、终点方向
             */
            ngql += "  RETURN  " +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(a) ELSE properties(b) END  AS startTag," +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(b) ELSE properties(a) END  AS endTag," +
                    "  e; ";
            log.info("生成查询子图的nGQL={}", ngql);

            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            Response response = graphDBOperations.executeNGQL(request);
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("querySubKnowledgeGraph异常,e={}", e);
            return APIResponse.failure(-1, "查询子图异常,e={}", e);
        }
    }

    /**
     * 创建子图实体、创建EDGE表、插入数据
     *
     * @param organizationId
     * @param subGraphCode
     * @param subGraphId
     * @param subGraphName
     * @param subGraphDesc
     * @param notifyURL
     * @param dataList
     * @throws Exception
     */
    private void extractSubGraph(String organizationId, String subGraphCode, String subGraphId, String subGraphName, String subGraphDesc, String notifyURL, List<AttributeVo> dataList) {

        //抽取结果:  0:成功;-1:失败
        Integer code = 0;
        //抽取结果信息
        String msg = "抽取子图成功";
        try {
            /**
             * 刚创建完EDGE后不可用,meta 服务先把 schema 写入，再由各 storaged 在下一个心跳周期（默认 10 s）内拉到本地缓存。只有等拉取完成，
             * storage 才承认这条 edge type 存在，否则就会报edge not found、Storage Error: Vertex or edge not found 等错
             */
            String edgeName = "knowledge_" + subGraphCode;
            log.info("等待EDGE表：{}可用,25s...", edgeName);
            Thread.sleep(25000);
            log.info("EDGE:{}已可用", edgeName);

            //创建索引
            List<String> propertyNameList = Arrays.asList("relationName");
            nebulaGraphOperationService.createIndex("edge", "knowledge_" + subGraphCode, propertyNameList);

            //遍历数据插入子图
            for (AttributeVo attributeVo : dataList) {
                List<AttributeVo.DataBean> innerDataList = attributeVo.getData();
                if (CollUtil.isNotEmpty(innerDataList)) {
                    for (AttributeVo.DataBean dataBean : innerDataList) {
                        /**
                         * dataBean格式：
                         * {
                         *     "meta": [//起点、终点信息
                         *         "{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_e4f0314642dc36559ae513c23cb6cdf7\",\"src\":\"ENTITY_59ef3e115c553aeb8a2df75b71058562\",\"type\":-3798,\"name\":\"knowledge_ENTITY_KnowledgeGraph_yjh\",\"ranking\":0}}"
                         *     ],
                         *     "row": [//关系属性
                         *         "{\"relationCode\":\"NULL\",\"abilityCode\":\"NULL\",\"REF_xianxingyinxing\":\"NULL\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"NULL\",\"relationName\":\"测试\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"
                         *     ]
                         *  }
                         */
                        List<String> metaList = dataBean.getMeta();
                        List<String> rowList = dataBean.getRow();
                        if (CollUtil.isNotEmpty(metaList) && CollUtil.isNotEmpty(rowList)) {
                            // 从meta中解析出src和dst
                            String metaJson = metaList.get(0);
                            JSONObject metaObj = new JSONObject(metaJson);
                            //idObj：{"ranking":0,"type":-4073,"dst":"yjh_11031342","src":"yjh_11031341","name":"knowledge_ENTITY_KnowledgeGraph2"}
                            JSONObject idObj = metaObj.getJSONObject("id");

                            //type为正时为正向关系，负时为反向关系,src和dst是无方向的,
                            Integer directionType = idObj.getInt("type");
                            Integer rank = idObj.getInt("ranking");
                            if (rank == null){
                                rank = 0;
                            }
                            String src;
                            String dst;
                            if(directionType > 0){
                                src = idObj.getString("src");
                                dst = idObj.getString("dst");
                            }else{
                                src = idObj.getString("dst");
                                dst = idObj.getString("src");
                            }

                            // 从row中解析出属性
                            String rowJson = rowList.get(0);
                            JSONObject rowObj = new JSONObject(rowJson);

                            // 构建字段名和值的列表
                            StringBuilder fieldNames = new StringBuilder();
                            StringBuilder fieldValues = new StringBuilder();

                            Iterator<String> keys = rowObj.keys();
                            boolean first = true;
                            while (keys.hasNext()) {
                                String key = keys.next();
                                String value = rowObj.getString(key);

                                if (!first) {
                                    fieldNames.append(", ");
                                    fieldValues.append(", ");
                                }

                                fieldNames.append("`").append(key).append("`");
                                if ("NULL".equals(value)) {
                                    fieldValues.append("NULL");
                                } else {
                                    fieldValues.append("'").append(value).append("'");
                                }

                                first = false;
                            }

                            // 组装插入新EDGE的语句
                            String insertNgql = "INSERT EDGE `" + edgeName + "` (" + fieldNames.toString() + ") VALUES '" + src + "'->'" + dst + "'@"+rank+":(" + fieldValues.toString() + ");";
                            log.info("extractSubGraphByCopyEntities-执行插入子图的nGQL语句={}", insertNgql);
                            //执行ngql
                            this.executeNgql(null, insertNgql);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("createSubKnowledgeGraph异常,e={}", e);
            msg = "生成子图失败,失败原因=" + e;
        }finally {
            Map<String, Object> params = null;
            try {
                // 异步通知抽取结果，notifyURL如http://192.168.6.26:8001/rgzn-api/zlfxMxtlSltp/updateGjzt?satoken=53099376-53b9-4f54-ac1d-52251ada6ed2
                if (StrUtil.isNotEmpty(notifyURL)) {
                    // 分隔URL和参数
                    String[] urlParts = notifyURL.split("\\?");
                    String url = urlParts[0];
                    String token = "";
                    if (urlParts.length > 1) {
                        String[] paramsArray = urlParts[1].split("&");
                        for (String param : paramsArray) {
                            if (param.startsWith("satoken=")) {
                                token = param.substring(8); // 获取token值
                                break;
                            }
                        }
                    }

                    // 构建请求参数
                    params = new HashMap<>();
                    params.put("subGraphCode", subGraphCode);
                    params.put("subGraphId", subGraphId);
                    params.put("code", code);
                    params.put("msg", msg);

                    // 发送POST请求，并将token放入header
                    log.info("createSubKnowledgeGraph-异步通知抽取结果,url={},satoken={},入参={}", url, token, JSON.toJSON(params));
                    String result = HttpUtil.createPost(url)
                            .header("satoken", token)
                            .body(JSON.toJSONString(params))
                            .execute()
                            .body();
                    log.info("createSubKnowledgeGraph-异步通知抽取结果响应结果={}", result);
                }
            } catch (Exception e) {
                log.error("createSubKnowledgeGraph-异步通知抽取结果异常notifyURL={},入参={},e={}", notifyURL, JSON.toJSON(params), e);
            }
        }
    }

    /**
     * 创建物化子图
     * @param organizationId
     * @param subGraphCode
     * @param subGraphId
     * @param subGraphName
     * @param subGraphDesc
     * @param notifyURL
     * @param dataList
     */
    private void extractSubGraphByCopyEntities(String organizationId, String subGraphCode, String subGraphId, String subGraphName, String subGraphDesc, String notifyURL, List<AttributeVo> dataList) {
        //抽取结果:  0:成功;-1:失败
        Integer code = 0;
        //抽取结果信息
        String msg = "抽取子图成功";
        try {
            /**
             * 刚创建完EDGE后不可用,meta 服务先把 schema 写入，再由各 storaged 在下一个心跳周期（默认 10 s）内拉到本地缓存。只有等拉取完成，
             * storage 才承认这条 edge type 存在，否则就会报edge not found、Storage Error: Vertex or edge not found 等错
             */
            String edgeName = "knowledge_" + subGraphCode;
            log.info("等待EDGE表：{}可用,25s...", edgeName);
            Thread.sleep(25000);
            log.info("EDGE:{}已可用", edgeName);

            //创建索引
            List<String> propertyNameList = Arrays.asList("relationName");
            nebulaGraphOperationService.createIndex("edge", "knowledge_" + subGraphCode, propertyNameList);

            //遍历数据插入子图EDGE
            for (AttributeVo attributeVo : dataList) {
                List<AttributeVo.DataBean> innerDataList = attributeVo.getData();
                if (CollUtil.isNotEmpty(innerDataList)) {
                    for (AttributeVo.DataBean dataBean : innerDataList) {
                        //meta中是节点,row中是关联属性
                        /**
                         * {
                         *     "meta": [
                         *         "{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_d572d0fe939531aabb7e703e0612b489\",\"src\":\"ENTITY_028357c7f8873d79812b605dfc18b900\",\"type\":-3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"
                         *     ],
                         *     "row": [
                         *         "{\"relationCode\":\"REF_juecepianhao\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"决策偏好\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"
                         *     ]
                         * }
                         */
                        List<String> metaList = dataBean.getMeta();
                        List<String> rowList = dataBean.getRow();
                        if (CollUtil.isNotEmpty(metaList) && CollUtil.isNotEmpty(rowList)) {
                            // 从meta中解析出src和dst
                            String metaJson = metaList.get(0);
                            JSONObject metaObj = new JSONObject(metaJson);
                            JSONObject idObj = metaObj.getJSONObject("id");
                            //type为正时为正向关系，负时为反向关系,src和dst是无方向的,
                            Integer directionType = idObj.getInt("type");
                            String src;
                            String dst;
                            if(directionType > 0){
                                src = idObj.getString("src");
                                dst = idObj.getString("dst");
                            }else{
                                src = idObj.getString("dst");
                                dst = idObj.getString("src");
                            }

                            // 从row中解析出属性
                            String rowJson = rowList.get(0);
                            JSONObject rowObj = new JSONObject(rowJson);
                            
                            // 构建字段名和值的列表
                            StringBuilder fieldNames = new StringBuilder();
                            StringBuilder fieldValues = new StringBuilder();
                            
                            Iterator<String> keys = rowObj.keys();
                            boolean first = true;
                            while (keys.hasNext()) {
                                String key = keys.next();
                                String value = rowObj.getString(key);
                                
                                if (!first) {
                                    fieldNames.append(", ");
                                    fieldValues.append(", ");
                                }
                                
                                fieldNames.append("`").append(key).append("`");
                                if ("NULL".equals(value)) {
                                    fieldValues.append("NULL");
                                } else {
                                    fieldValues.append("'").append(value).append("'");
                                }
                                
                                first = false;
                            }
                            
                            // 组装插入新EDGE的语句
                            String insertNgql = "INSERT EDGE `" + edgeName + "` (" + fieldNames.toString() + ") VALUES '" + src + "'->'" + dst + "'@0:(" + fieldValues.toString() + ");";
                            log.info("extractSubGraphByCopyEntities-执行插入子图的nGQL语句={}", insertNgql);
                            //执行ngql
                            this.executeNgql(null, insertNgql);
                        }
                    }
                }
            }

            /**
             * 复制实体：1.复制tag 2.复制vid
             */
            copyTagAndData(subGraphCode);

        } catch (Exception e) {
            log.error("extractSubGraphByCopyEntities异常,e={}", e);
            msg = "生成子图失败,失败原因=" + e;
        }finally {
            Map<String, Object> params = null;
            try {
                // 异步通知抽取结果，notifyURL如http://192.168.6.26:8001/rgzn-api/zlfxMxtlSltp/updateGjzt?satoken=53099376-53b9-4f54-ac1d-52251ada6ed2
                if (StrUtil.isNotEmpty(notifyURL)) {
                    // 分隔URL和参数
                    String[] urlParts = notifyURL.split("\\?");
                    String url = urlParts[0];
                    String token = "";
                    if (urlParts.length > 1) {
                        String[] paramsArray = urlParts[1].split("&");
                        for (String param : paramsArray) {
                            if (param.startsWith("satoken=")) {
                                token = param.substring(8); // 获取token值
                                break;
                            }
                        }
                    }

                    // 构建请求参数
                    params = new HashMap<>();
                    params.put("subGraphCode", subGraphCode);
                    params.put("subGraphId", subGraphId);
                    params.put("code", code);
                    params.put("msg", msg);

                    // 发送POST请求，并将token放入header
                    log.info("extractSubGraphByCopyEntities-异步通知抽取结果,url={},satoken={},入参={}", url, token, JSON.toJSON(params));
                    String result = HttpUtil.createPost(url)
                            .header("satoken", token)
                            .body(JSON.toJSONString(params))
                            .execute()
                            .body();
                    log.info("extractSubGraphByCopyEntities-异步通知抽取结果响应结果={}", result);
                }
            } catch (Exception e) {
                log.error("extractSubGraphByCopyEntities-异步通知抽取结果异常notifyURL={},入参={},e={}", notifyURL, JSON.toJSON(params), e);
            }
        }
    }

    /**
     * 复制TAG表
     * @param subGraphCode
     */
    private void copyTagAndData(String subGraphCode) {
        try {
            //查询子图中点的tag和vid
            Response tagAndVidsResponse = nebulaGraphOperationService.getTagAndVidsFromEdge(ymlPropConfig.getNebulaAbilityCenterCode(), "knowledge_" + subGraphCode);
            if (tagAndVidsResponse.getCode() == Response.COMMON_SUCCESS) {
                //要复制的tag和vid
                List<Map<String, String>> sourceTagAndVidList = new ArrayList<>();
                //要复制的tag,可能有重复的,用set去重
                Set<String> sourceTagSet = new HashSet<>();

                List<AttributeVo> dataList = (List<AttributeVo>) tagAndVidsResponse.getData();
                if (CollUtil.isNotEmpty(dataList)) {
                    //提取出要复制的tag和vid
                    for (AttributeVo.DataBean dataBean : dataList.get(0).getData()) {
                        /**
                         * [
                         *   "[\"twin_entity_DT_1729045807\"]", //tag,一个点在多个vid中时有多个值
                         *   "ENTITY_9db70f5a36b63a18af8168ba0b0e9cea" //vid
                         * ]
                         */
                        List<String> rowList = dataBean.getRow();
                        String tagListStr = rowList.get(0);
                        List<String> tagList = JSON.parseArray(tagListStr, String.class);
                        /**
                         * 从tagList中取出带twin_entity_DT前缀的tag,因为复制后的tag会在子图里也有,不要取子图里的
                         * twin_entity_DT开头的是最初的本体表
                         * copy_twin_entity_DT_XXXXX_[子图code]是复制的本体表
                         */
                        String tag = tagList.stream().filter(item -> item.startsWith("twin_entity_DT")).findFirst().orElse(null);
                        String vid = rowList.get(1);
                        if (StrUtil.isNotEmpty(tag) && StrUtil.isNotEmpty(vid)) {
                            Map<String, String> tagAndVid = new HashMap<>();
                            tagAndVid.put("tag", tag);
                            tagAndVid.put("vid", vid);
                            sourceTagAndVidList.add(tagAndVid);
                            sourceTagSet.add(tag);
                        }
                    }

                    /**
                     * 开始创建TAG操作
                     * 先创建tag表结构再插入数据,不要同时进行
                     */
                    //1.创建新TAG表结构
                    for (String sourceTagName : sourceTagSet) {
                        //复制后的tag名称,copy_【原tag名】_【子图编码】
                        String targetTagName = "copy_" + sourceTagName + "_" + subGraphCode;
                        //复制tag表结构
                        nebulaGraphOperationService.copyTagDefinition(ymlPropConfig.getNebulaAbilityCenterCode(), sourceTagName, targetTagName);
                    }

                    /**
                     * 尝试使用新创建的 Tag 可能会失败，因为创建是异步实现的。为确保数据同步，后续操作能顺利进行，请等待 2 个心跳周期（20 秒）。
                     * 如果需要修改心跳间隔，请为所有配置文件修改参数heartbeat_interval_secs，默认为10s
                     * PS:实际测试等待heartbeat_interval_secs以上就行
                     */
                    Thread.sleep(12000L);

                    //2.向新tag表中插入数据
                    for (Map<String, String> tagAndVid : sourceTagAndVidList) {
                        String sourceTagName = tagAndVid.get("tag");
                        //复制后的tag名称,原来的tag名前面加上copy_【子图编码】_
                        String targetTagName = "copy_" + sourceTagName + "_" + subGraphCode;
                        String vid = tagAndVid.get("vid");
                        //复制tag数据到新tag
                        nebulaGraphOperationService.copyTagDataByVid(ymlPropConfig.getNebulaAbilityCenterCode(), sourceTagName, targetTagName, vid);
                    }
                }
            }
        } catch (Exception e) {
            log.error("extractSubGraphByCopyEntities-复制TAG表异常,e：{}", e);
        }
    }

    /**
     * 执行nGQL
     * @param spaceName
     * @param ngql
     * @return
     * @throws Exception
     */
    public APIResponse<Object> executeNgql(String spaceName, String ngql) throws Exception {
        NGQLQueryDto request = NGQLQueryDto.builder()
                .spaceName(spaceName)
                .nGQL(ngql)
                .build();
        Response response = graphDBOperations.executeNGQL(request);
        return APIResponse.success(response.getData());
    }

    /**
     * 创建子图实体
     * @param organizationId
     * @param subGraphCode
     * @param subGraphName
     * @param subGraphDesc
     * @throws Exception
     */
    private String createSubGraphEntity(String abilityCode, String organizationId, String subGraphCode, String subGraphName, String subGraphDesc) throws Exception {
        try {
            DigitalTwinEntityService digitalTwinEntityService = (DigitalTwinEntityService) ResourceManager.getInstance().getEntity("DigitalTwinEntityService");
            String twinCode = "KnowledgeGraph";
            String twinName = "知识图谱";
            int entityType = 1;//1-组织实体
            LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                    .twinCode(twinCode)
                    .abilityCode(abilityCode)
                    .entityCode(subGraphCode)
                    .entityDataId(subGraphCode).build();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                //addEntityDataSet={"code":0,"msg":"请求成功！","data":{"schema":[{"code":"status","dataType":"BOOLEAN","ordinal":0},{"code":"message","dataType":"STRING","ordinal":0}],"data":[{"message":"ae6702b5-df9b-4041-82f9-6fc9f3828680","status":true}]}}
                DataSet addEntityDataSet = digitalTwinEntityService.addOrganizationEntity(subGraphName, subGraphCode,
                        twinCode, twinName, organizationId, subGraphDesc,
                        abilityCode, entityType, null, null, null, null);

                KVCollection firstRow = addEntityDataSet.getFirstRow();
                Boolean addEntityResult = (Boolean) firstRow.getValue("status");
                if (!addEntityResult) {
                    APIResponse.failure(-1, "生成子图失败,message={}" + firstRow.getStringValue("message"));
                }
                //生成的子图实体id
                String entityId = firstRow.getStringValue("message");
                return entityId;
            }
        } catch (Exception e) {
            log.error("createSubGraphEntity异常,e={}", e);
        }
        return null;
    }

    /**
     * 通过实体code查实体详情
     *
     * @param entityCode
     * @return
     */
    @Override
    public APIResponse<Object> getEntityDetailByEntityCode(String entityCode) {
        try {
            Response response = graphDBOperations.getEntityDetailByEntityCode(entityCode);
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("getEntityDetailByEntityCode异常,e={}", e);
        }
        return null;
    }

    /**
     * 通过实体code和关系查关系实体
     *
     * @param graphCode
     * @param entityCode
     * @param relations
     * @return
     */
    @Override
    public APIResponse<Object> getRelaEntitiesByEntityCodeAndRelation(String graphCode, String entityCode, List<JSONObject> relations) {
        try {
            //组装关系条件
            StringBuilder relationCondition = new StringBuilder();

            if (CollUtil.isNotEmpty(relations)) {
                relationCondition.append(" AND (");
                for (int i = 0; i < relations.size(); i++) {
                    //多个关系间是或
                    if (i > 0) {
                        relationCondition.append(" OR ");
                    }
                    RelationPropertyCodeAndValueDto relation = JSON.parseObject(relations.get(i).toString(), RelationPropertyCodeAndValueDto.class);

                    /**
                     * 关系属性和关系值,接拼成下面的格式
                     * 单个值：AND e.relationName == '对抗'
                     * 多个值：AND e.relationName IN ['对抗', '协同']
                     */
                    String relationPropertyCode = relation.getRelationPropertyCode();
                    String condition = relation.getCondition();
                    List<String> relationPropertyValues = relation.getRelationPropertyValues();
                    //编码、条件和值都不为空时才组合条件
                    if (StrUtil.isNotEmpty(relationPropertyCode) && StrUtil.isNotEmpty(condition) && CollUtil.isNotEmpty(relationPropertyValues)) {
                        relationCondition.append("e.").append(relationPropertyCode);
                        if ("IN".equalsIgnoreCase(condition)) {
                            relationCondition.append(" IN [");
                            for (int j = 0; j < relationPropertyValues.size(); j++) {
                                if (j > 0) {
                                    relationCondition.append(", ");
                                }
                                relationCondition.append("\"").append(relationPropertyValues.get(j)).append("\"");
                            }
                            relationCondition.append("]");
                        } else {
                            relationCondition.append(" ").append(condition).append(" \"").append(relationPropertyValues.get(0)).append("\"");
                        }
                    }
                }
                relationCondition.append(")");
            }
            //接拼后的格式：MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE id(a)== 'ENTITY_DT_lianmengouyajingjilianmeng' RETURN properties(b) as endTag
            String ngql = "MATCH (a)-[e:knowledge_"+graphCode+"]-(b) WHERE id(a)== '" + entityCode + "'";
            // 添加关系属性条件,判断下为AND ()时不接拼
            if (relationCondition.length() > 0 && !relationCondition.toString().trim().equalsIgnoreCase("AND ()")) {
                ngql += relationCondition.toString();
            }
            ngql += " RETURN properties(b) as endTag ";

            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":100000,"msg":"请求成功！","data":[{"latencyInUs":20034,"spaceName":"kl_ability_center","data":[{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_zhongguo055xingquzhujianqianchuduimahaixia\"->\"ENTITY_meiriaoduikangbei2024donghaiduan\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]},{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_2024nian7yueyinduduizhongguogangtiezhengsho\"->\"ENTITY_2024nian8yuezhongyinjuxingdi22cibianjingshi\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]}],"columns":["insertNgql"],"errors":{"code":0}}]}
            Response response = graphDBOperations.executeNGQL(request);
            if (Response.success().getCode() == response.getCode()) {
                // 处理返回的row数据
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                if (CollUtil.isNotEmpty(dataList)) {
                    return APIResponse.success(dataList);
                } else {
                    log.info("执行ngql={}没有符合条件的数据", ngql);
                    return APIResponse.failure(-1, "没有符合条件的数据");
                }
            }
        } catch (Exception e) {
            log.error("getRelaEntitiesByEntityCodeAndRelation异常,e={}", e);
        }
        return null;
    }

    /**
     * 通过实体code查询直接关联实体详情和关系属性
     *
     * @param graphCode
     * @param entityCode
     * @return
     */
    @Override
    public APIResponse<Object> getRelaEntitiesAndRelationsByEntityCode(String graphCode, String entityCode) {
        try {
            //组装关系条件
            StringBuilder relationCondition = new StringBuilder();

            //接拼后的格式：MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b) WHERE id(a)== 'ENTITY_DT_lianmengouyajingjilianmeng' RETURN properties(b) as endTag
            String ngql = "MATCH (a)-[e:knowledge_"+graphCode+"]-(b) WHERE id(a)== '" + entityCode + "'"
                    + " RETURN properties(b) as endTag, e as relation ";

            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":0,"msg":"请求成功！","data":[{"latencyInUs":13832,"spaceName":"kl_ability_center","data":[{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_1744633905c73b4a82039ceccf7f5b76\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_107327175\\\"]\",\"code\":\"ENTITY_1744633905c73b4a82039ceccf7f5b76\",\"entityCode\":\"ENTITY_1744633905c73b4a82039ceccf7f5b76\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"9b6b32f1-f784-4b48-8fc5-cb805fd2924c\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"性格特征_精英主义\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"entityName\":\"精英主义\",\"name\":\"精英主义\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"精英主义\",\"PROP_generalPropertyCode·Attr_xinggemiaoshu\":\"精英主义\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_xinggetezheng\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"性格特征\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_66fa103921b03ed1bb83c0af7e8db285\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_1040131149\\\"]\",\"code\":\"ENTITY_66fa103921b03ed1bb83c0af7e8db285\",\"entityCode\":\"ENTITY_66fa103921b03ed1bb83c0af7e8db285\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"6632bf5c-21a6-454b-ab94-1aa5c3495efc\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"决策偏好_绿色转型\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"PROP_generalPropertyCode·Attr_juecepianhaomiaoshu\":\"绿色转型\",\"entityName\":\"绿色转型\",\"name\":\"绿色转型\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"绿色转型\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_juecepianhao\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"决策偏好\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_8b803438b0bc38fda0680ad36d094be4\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_1040131149\\\"]\",\"code\":\"ENTITY_8b803438b0bc38fda0680ad36d094be4\",\"entityCode\":\"ENTITY_8b803438b0bc38fda0680ad36d094be4\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"2c7fe474-a753-4032-b648-506a84a74ff7\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"决策偏好_技术主权\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"PROP_generalPropertyCode·Attr_juecepianhaomiaoshu\":\"技术主权\",\"entityName\":\"技术主权\",\"name\":\"技术主权\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"技术主权\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_juecepianhao\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"决策偏好\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_8c9d8c311f2d34b5b4d401dd754491f2\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_107327175\\\"]\",\"code\":\"ENTITY_8c9d8c311f2d34b5b4d401dd754491f2\",\"entityCode\":\"ENTITY_8c9d8c311f2d34b5b4d401dd754491f2\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"8932ea27-f58a-4081-ad51-9bfc13973832\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"性格特征_理想主义\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"entityName\":\"理想主义\",\"name\":\"理想主义\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"理想主义\",\"PROP_generalPropertyCode·Attr_xinggemiaoshu\":\"理想主义\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_xinggetezheng\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"性格特征\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_93cb5ece0af03186ab1022ec67290793\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_107327175\\\"]\",\"code\":\"ENTITY_93cb5ece0af03186ab1022ec67290793\",\"entityCode\":\"ENTITY_93cb5ece0af03186ab1022ec67290793\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"4edca947-f026-453b-9be7-f8d8ed352fbd\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"性格特征_亲欧\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"entityName\":\"亲欧\",\"name\":\"亲欧\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"亲欧\",\"PROP_generalPropertyCode·Attr_xinggemiaoshu\":\"亲欧\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_xinggetezheng\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"性格特征\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_bbd95dec44c931e68512e1f186881f72\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_1040131149\\\"]\",\"code\":\"ENTITY_bbd95dec44c931e68512e1f186881f72\",\"entityCode\":\"ENTITY_bbd95dec44c931e68512e1f186881f72\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"819fe5e1-6455-447f-82fe-02485b7e7399\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"决策偏好_欧洲战略自主\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"PROP_generalPropertyCode·Attr_juecepianhaomiaoshu\":\"欧洲战略自主\",\"entityName\":\"欧洲战略自主\",\"name\":\"欧洲战略自主\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"欧洲战略自主\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_juecepianhao\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"决策偏好\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_d3344b4946c6327584d77e2e92c4d37b\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_1040131149\\\"]\",\"code\":\"ENTITY_d3344b4946c6327584d77e2e92c4d37b\",\"entityCode\":\"ENTITY_d3344b4946c6327584d77e2e92c4d37b\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"f46d420f-c4d0-4c4b-89e6-f883e0edb18b\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"决策偏好_欧洲一体化\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"PROP_generalPropertyCode·Attr_juecepianhaomiaoshu\":\"欧洲一体化\",\"entityName\":\"欧洲一体化\",\"name\":\"欧洲一体化\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"欧洲一体化\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_juecepianhao\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"决策偏好\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]},{"meta":["[]","{\"type\":\"edge\",\"id\":{\"dst\":\"ENTITY_e77ce38b86213f31902aada5aae43f83\",\"src\":\"ENTITY_e23e3824111c3a5ba7648c9db56082eb\",\"type\":3684,\"name\":\"knowledge_ENTITY_KnowledgeGraph\",\"ranking\":1}}"],"row":["{\"lineage\":\"[\\\"DigitalTwin\\\",\\\"DT_domain\\\",\\\"DT_107327175\\\"]\",\"code\":\"ENTITY_e77ce38b86213f31902aada5aae43f83\",\"entityCode\":\"ENTITY_e77ce38b86213f31902aada5aae43f83\",\"abilityCode\":\"kl_ability_center\",\"entityId\":\"2e08d7be-25e1-4a00-9554-6daf6ce9a7b6\",\"organizationTree\":\"[[\\\"ENTITY_KnowledgeGraph\\\"]]\",\"PROP_generalPropertyCode·Attr_shitibianma\":\"性格特征_改革派\",\"parentName\":\"15ed62cafa294d759f6ead941379fa73\",\"entityName\":\"改革派\",\"name\":\"改革派\",\"PROP_generalPropertyCode·Attr_shitimingcheng\":\"改革派\",\"PROP_generalPropertyCode·Attr_xinggemiaoshu\":\"改革派\",\"alias\":\"[]\"}","{\"test\":\"NULL\",\"relationCode\":\"REF_xinggetezheng\",\"abilityCode\":\"kl_ability_center\",\"REF_ceshiguanxiheshuxingdingyi1010\":\"NULL\",\"REF_xianxingyinxing\":\"显性\",\"REF_jieshushijian\":\"NULL\",\"REF_guanxileixing\":\"\",\"relationName\":\"性格特征\",\"REF_guanxiquanzhong\":\"NULL\",\"REF_kaishishijian\":\"NULL\",\"linkType\":\"NULL\"}"]}],"totalNum":0,"columns":["endTag","e"],"errors":{"code":0}}]}
            Response response = graphDBOperations.executeNGQL(request);
            if (Response.success().getCode() == response.getCode()) {
                // 处理返回的row数据
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                if (CollUtil.isNotEmpty(dataList)) {
                    return APIResponse.success(dataList);
                } else {
                    log.info("执行ngql={}没有符合条件的数据", ngql);
                    return APIResponse.failure(-1, "没有符合条件的数据");
                }
            }
        } catch (Exception e) {
            log.error("getRelaEntitiesAndRelationsByEntityCode异常,e={}", e);
            return APIResponse.failure(-1, "查询异常:"+e);
        }
        return null;
    }

    /**
     * 查询图谱字段定义
     *
     * @param graphCode
     * @return
     */
    @Override
    public APIResponse<Object> getKnowledgeGraphEdgeSchema(String graphCode) {
        try {
            KnowledgeGraphEdgeCreateDto entityCode = KnowledgeGraphEdgeCreateDto.builder()
                    .organizationEntityCode(graphCode)
                    .build();
            Response response = graphDBOperations.getKnowledgeGraphEdgeColumns(entityCode);
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("getKnowledgeGraphEdgeSchema异常,e={}", e);
            return APIResponse.failure(-1, "查询图谱字段定义异常:"+e);
        }
    }

    /**
     * 通过本体code查询当前本体下所有实体
     *
     * @param twinCode
     * @param sortBy
     * @param sortOrder
     * @param pageNum
     * @param pageSize
     * @return
     */
    @Override
    public APIResponse<Object> getEntityDataByTwinCode(String twinCode, String sortBy, String sortOrder, Integer pageNum, Integer pageSize) {
        try {
            Response response = graphDBOperations.getEntityDataByTwinCode(twinCode, sortBy, sortOrder, pageNum, pageSize);
            return APIResponse.success(response.getData());
        } catch (Exception e) {
            log.error("getEntityDataByTwinCode异常,e={}", e);
            return APIResponse.failure(-1, "通过本体code查询当前本体下所有实体:"+e);
        }
    }

    /**
     * 根据本体code+属性(可选)查所有实体数量
     *
     * @param twinCode
     * @param relations
     * @return
     */
    @Override
    public APIResponse<Object> getEntityNumByTwinCodeAndProperties(List<JSONObject> twinCodeAndProperties) {
        try {
            //组装属性过滤条件
            StringBuilder propertyCondition = new StringBuilder();

            if (CollUtil.isEmpty(twinCodeAndProperties)) {
                return APIResponse.failure(-1, "twinCodeAndProperties不能为空");
            }
            List<KGEntityStatisticsResponseDto> resultList = new ArrayList<>();

            for (JSONObject twinCodeAndPropertyJsonObj : twinCodeAndProperties) {
                KGTwinCodeAndPropertiesDto twinCodeAndPropertyDto = JSON.parseObject(twinCodeAndPropertyJsonObj.toString(), KGTwinCodeAndPropertiesDto.class);
                String twinCode = twinCodeAndPropertyDto.getTwinCode();
                //实体数量,默认为0
                int entityNum = 0;
                //属性和值,可选
                List<KGPropertyCodeAndValuesDto> propertyCodeAndValues = twinCodeAndPropertyDto.getPropertyCodeAndValues();
                //不过滤属性
                if (CollUtil.isNotEmpty(propertyCodeAndValues)) {
                    /**
                     * MATCH (v:twin_entity_DT_EVENT)
                     * WHERE v.twin_entity_DT_EVENT.entityName == "中美气候特使上海会谈"
                     * RETURN COUNT(v);
                     */
                    propertyCondition.append(" AND (");
                    //遍历本体进行统计
                    for (int i = 0; i < propertyCodeAndValues.size(); i++) {
                        //多个属性是且
                        if (i > 0) {
                            propertyCondition.append(" AND ");
                        }
                        KGPropertyCodeAndValuesDto propertyCodeAndValuesDto = propertyCodeAndValues.get(i);

                        /**
                         * 关系属性和关系值,接拼成下面的格式
                         * 单个值：AND e.relationName == '对抗'
                         * 多个值：AND e.relationName IN ['对抗', '协同']
                         */
                        String propertyCode = propertyCodeAndValuesDto.getPropertyCode();
                        String condition = propertyCodeAndValuesDto.getCondition();
                        List<String> relationPropertyValues = propertyCodeAndValuesDto.getPropertyValues();
                        //编码、条件和值都不为空时才组合条件
                        if (StrUtil.isNotEmpty(propertyCode) && StrUtil.isNotEmpty(condition) && CollUtil.isNotEmpty(relationPropertyValues)) {
                            propertyCondition.append("v.twin_entity_").append(twinCode).append(".").append(propertyCode);
                            if ("IN".equalsIgnoreCase(condition)) {
                                propertyCondition.append(" IN [");
                                for (int j = 0; j < relationPropertyValues.size(); j++) {
                                    if (j > 0) {
                                        propertyCondition.append(", ");
                                    }
                                    propertyCondition.append("\"").append(relationPropertyValues.get(j)).append("\"");
                                }
                                propertyCondition.append("]");
                            } else {
                                //非IN时
                                propertyCondition.append(" ").append(condition).append(" \"").append(relationPropertyValues.get(0)).append("\"");
                            }
                        }
                    }
                    propertyCondition.append(")");
                }
                String tag = ":twin_entity_" + twinCode;
                String ngql = String.format("MATCH p=(v %s) WHERE 1==1 ", tag);
                // 添加关系属性条件,判断下为AND ()时不接拼
                if (propertyCondition.length() > 0 && !propertyCondition.toString().trim().equalsIgnoreCase("AND ()")) {
                    ngql += propertyCondition.toString();
                }
                ngql += " RETURN COUNT(v) ";

                NGQLQueryDto ngqlQueryDto = NGQLQueryDto.builder()
                        .nGQL(ngql)
                        .build();
                //取data->data中每个元素的row response={"code":0,"msg":"请求成功！","data":[{"latencyInUs":3367,"spaceName":"kl_ability_center","data":[{"meta":[null],"row":["2"]}],"columns":["COUNT(v)"],"errors":{"code":0}}]}
                Response response = graphDBOperations.executeNGQL(ngqlQueryDto);
                if (Response.success().getCode() == response.getCode()) {
                    // 处理返回的row数据
                    List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                    if (CollUtil.isNotEmpty(dataList)) {
                        AttributeVo attributeVo = dataList.get(0);
                        List<AttributeVo.DataBean> innerDataList = attributeVo.getData();
                        if (CollUtil.isNotEmpty(innerDataList)) {
                            AttributeVo.DataBean dataBean = innerDataList.get(0);
                            List<String> rowList = dataBean.getRow();
                            if (CollUtil.isNotEmpty(rowList)) {
                                entityNum = Integer.parseInt(rowList.get(0));
                            }
                        }
                    } else {
                        log.info("执行ngql={}没有符合条件的数据", ngql);
                        return APIResponse.failure(-1, "没有符合条件的数据");
                    }
                }else{
                    log.info("执行ngql={}错误：{}", ngql, response.getData());
                }
                KGEntityStatisticsResponseDto kgEntityStatisticsResponseDto = KGEntityStatisticsResponseDto.builder()
                        .twinCode(twinCode)
                        .entityNum(entityNum)
                        .build();
                resultList.add(kgEntityStatisticsResponseDto);
            }
            return APIResponse.success(resultList);
        } catch (Exception e) {
            log.error("getEntityNumByTwinCodeAndRelation异常,e={}", e);
            return APIResponse.failure(-1, "获取实体数量异常:"+e);
        }
    }

    /**
     * 通过关系属性统计关系数量
     *
     * @param graphCode
     * @param request
     * @return
     */
    @Override
    public APIResponse<Object> getEntityNumByGraphCodeAndRelaProperties(String graphCode, List<JSONObject> relations) {
        try {
            //组装属性过滤条件
            StringBuilder propertyCondition = new StringBuilder();

            if (CollUtil.isEmpty(relations)) {
                return APIResponse.failure(-1, "relations不能为空");
            }
            List<KGRelationNumStatisticsResponseDto> resultList = new ArrayList<>();

            //组装关系条件
            for (int i = 0; i < relations.size(); i++) {
                //关系数量,默认为0
                int relatioNum = 0;

                StringBuilder relationCondition = new StringBuilder();
                RelationPropertyCodeAndValueDto relation = JSON.parseObject(relations.get(i).toString(), RelationPropertyCodeAndValueDto.class);

                /**
                 * 关系属性和关系值,接拼成下面的格式
                 * 单个值：AND e.relationName == '对抗'
                 * 多个值：AND e.relationName IN ['对抗', '协同']
                 */
                String relationPropertyCode = relation.getRelationPropertyCode();
                String condition = relation.getCondition();
                List<String> relationPropertyValues = relation.getRelationPropertyValues();
                //编码、条件和值都不为空时才组合条件
                if (StrUtil.isNotEmpty(relationPropertyCode) && StrUtil.isNotEmpty(condition) && CollUtil.isNotEmpty(relationPropertyValues)) {
                    //多个关系间是且
                    relationCondition.append(" AND ");
                    relationCondition.append("e.").append(relationPropertyCode);
                    if ("IN".equalsIgnoreCase(condition)) {
                        relationCondition.append(" IN [");
                        for (int j = 0; j < relationPropertyValues.size(); j++) {
                            if (j > 0) {
                                relationCondition.append(", ");
                            }
                            relationCondition.append("\"").append(relationPropertyValues.get(j)).append("\"");
                        }
                        relationCondition.append("]");
                    } else {
                        relationCondition.append(" ").append(condition).append(" \"").append(relationPropertyValues.get(0)).append("\"");
                    }
                }
                /**
                 * 接拼后的nGQL
                 * MATCH (a)-[e:knowledge_ENTITY_KnowledgeGraph]-(b)
                 * WHERE 1==1
                 * AND e.relationName =="包含"
                 * RETURN COUNT(e)
                 */
                String ngql = "MATCH (a)-[e:knowledge_"+graphCode+"]-(b) WHERE 1==1 ";
                // 添加关系属性条件,判断下为AND ()时不接拼
                if (relationCondition.length() > 0 && !relationCondition.toString().trim().equalsIgnoreCase("AND ()")) {
                    ngql += relationCondition.toString();
                }
                ngql += " RETURN COUNT(e) ";

                NGQLQueryDto ngqlQueryDto = NGQLQueryDto.builder()
                        .nGQL(ngql)
                        .build();
                //取data->data中每个元素的row response={"code":100000,"msg":"请求成功！","data":[{"latencyInUs":20034,"spaceName":"kl_ability_center","data":[{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_zhongguo055xingquzhujianqianchuduimahaixia\"->\"ENTITY_meiriaoduikangbei2024donghaiduan\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]},{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_2024nian7yueyinduduizhongguogangtiezhengsho\"->\"ENTITY_2024nian8yuezhongyinjuxingdi22cibianjingshi\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]}],"columns":["insertNgql"],"errors":{"code":0}}]}
                Response response = graphDBOperations.executeNGQL(ngqlQueryDto);
                if (Response.success().getCode() == response.getCode()) {
                    // 处理返回的row数据
                    List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                    if (CollUtil.isNotEmpty(dataList)) {
                        AttributeVo attributeVo = dataList.get(0);
                        List<AttributeVo.DataBean> innerDataList = attributeVo.getData();
                        if (CollUtil.isNotEmpty(innerDataList)) {
                            AttributeVo.DataBean dataBean = innerDataList.get(0);
                            List<String> rowList = dataBean.getRow();
                            if (CollUtil.isNotEmpty(rowList)) {
                                relatioNum = Integer.parseInt(rowList.get(0));
                            }
                        }
                    } else {
                        log.info("执行ngql={}没有符合条件的数据", ngql);
                        return APIResponse.failure(-1, "没有符合条件的数据");
                    }
                }
                KGRelationNumStatisticsResponseDto kgEntityStatisticsResponseDto = KGRelationNumStatisticsResponseDto.builder()
                        .relationPropertyCode(relationPropertyCode)
                        .relationPropertyValues(relationPropertyValues)
                        .relationNum(relatioNum)
                        .build();
                resultList.add(kgEntityStatisticsResponseDto);
            }

            return APIResponse.success(resultList);
        } catch (Exception e) {
            log.error("getEntityNumByGraphCodeAndRelaProperties异常,e={}", e);
            return APIResponse.failure(-1, "获取关系数量异常:"+e);
        }
    }

    /**
     * @param limit
     * @param queryContent
     * @param minScore
     * @param filterCollection
     * @return {"code":0,"data":[{"document":{"text":"{\"entityCode\":\"ENTITY_9b928a12210948ffbf1ad626e53094c3\",\"entityName\":\"台海事件\",\"propertyList\":[]}"},"index":1,"relevance_score":0.7734375},{"document":{"text":"{\"entityCode\":\"ENTITY_cc3d1690f89a4055af271cd5006012df\",\"entityName\":\"台海事件\",\"propertyList\":[]}"},"index":0,"relevance_score":0.75830078125},{"document":{"text":"{\"entityCode\":\"ENTITY_4d83fc3986183720b064f56aec021ab1\",\"entityName\":\"海峡导弹试射演习\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1996-03-08夜间，二炮向高雄西南30-150海里、基隆外海29海里各射3枚东风-15，共4枚弹头飞越台岛上空。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_海峡导弹试射演习_中华人民共和国_19960308\",\"Attr_shitimingcheng\":\"海峡导弹试射演习\",\"Attr_shijianyingxiang\":\"岛内民航改道、股市跌停；美急调\“独立\”\“尼米兹\”2航母战斗群抵台东海域。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":73,"relevance_score":0.73779296875},{"document":{"text":"{\"entityCode\":\"ENTITY_1e55677ecf2937d09c25531599dfa9fe\",\"entityName\":\"解放军台海联合演训\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"2022年8月4日至10日，中国人民解放军东部战区在台岛周边海空域开展大规模联合军事行动，进行联合封控、对海突击、对陆打击、联合反潜等科目演练，突破所谓\“海峡中线\”，部分区域进入台湾\“12海里领海线\”，对台湾形成事实封锁。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_台海联合演训_中国_20220804\",\"Attr_shitimingcheng\":\"解放军台海联合演训\",\"Attr_shijianyingxiang\":\"展示中国军事实力，震慑\“台独\”势力和外部干涉，改变台海地区军事态势，提升联合作战能力，强化对台海地区的实际控制力。\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":10,"relevance_score":0.73583984375},{"document":{"text":"{\"entityCode\":\"ENTITY_5172a326f397367f916b5ee5dee0932e\",\"entityName\":\"解放军宣布12海里领海\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1958-09-04，中国政府发表《关于领海的声明》，首次划定12海里领海线，并明确\“金门、马祖位于中国内水\”。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_解放军宣布12海里领海_中华人民共和国_19580904\",\"Attr_shitimingcheng\":\"解放军宣布12海里领海\",\"Attr_shijianyingxiang\":\"美台军舰若再靠近即构成\“入侵\”，为后续\“护航\—反护航\”提供法理依据；国际航运界高度关注。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"政治\"}}]}"},"index":25,"relevance_score":0.71337890625},{"document":{"text":"{\"entityCode\":\"ENTITY_9312054fd9df36749c0a3aac10a4f9bb\",\"entityName\":\"美方双航母逼近台海\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1996-03-16至03-30，\“独立\”号、\“尼米兹\”号会合于台岛以东200海里，共载机180架，编队含巡洋舰、驱逐舰12艘。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_美方双航母逼近台海_美国_19960316\",\"Attr_shitimingcheng\":\"美方双航母逼近台海\",\"Attr_shijianyingxiang\":\"中美海军48年来最接近实战对峙；后随中方3-25演习结束而撤离，危机落幕。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":30,"relevance_score":0.70654296875},{"document":{"text":"{\"entityCode\":\"ENTITY_a04881d305dd3834b35645291a1bd437\",\"entityName\":\"海峡登陆作战演习\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1996-03-12至03-25，解放军在福建沿海出动驱逐舰、护卫舰、扫雷舰、登陆舰百余艘，联合空军、陆航、导弹火力演练大举登陆。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_海峡登陆作战演习_中华人民共和国_19960312\",\"Attr_shitimingcheng\":\"海峡登陆作战演习\",\"Attr_shijianyingxiang\":\"美航母逼近至台岛以东200海里；台军成立\“永固\”战备小组，岛内出现挤兑美元、抢购粮食。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":67,"relevance_score":0.69775390625},{"document":{"text":"{\"entityCode\":\"ENTITY_b6a9159e31053220aafac213b85a8142\",\"entityName\":\"解放军空军入闽\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1958-07-27至08-13，6个歼击师520余架米格-17、歼-5转场福建一线机场，夺取制空权。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_解放军空军入闽_中华人民共和国_19580727\",\"Attr_shitimingcheng\":\"解放军空军入闽\",\"Attr_shijianyingxiang\":\"空战13次，击落击伤国民党军机23架，为后续大规模炮击提供空中掩护。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":93,"relevance_score":0.693359375},{"document":{"text":"{\"entityCode\":\"ENTITY_b99de51b07723dcbbc5dc005d6d823b9\",\"entityName\":\"美舰首次护航入侵领海\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1958-09-07，美第七舰队2艘重巡洋舰+5艘驱逐舰进入金门料罗湾12海里内，为国民党军\“中\”字号运输舰护航。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_美舰首次护航入侵领海_美国_19580907\",\"Attr_shitimingcheng\":\"美舰首次护航入侵领海\",\"Attr_shijianyingxiang\":\"直接触发9月8日大规模炮击；中美首次出现\“舰对炮\”正面摩擦，危机升级。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":75,"relevance_score":0.6787109375},{"document":{"text":"{\"entityCode\":\"ENTITY_63584c714f9d397cbf5cbe652a56a390\",\"entityName\":\"闽南三军联合作战演习\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1995-11-25至12-05，南京军区陆海空10余万人于闽南举行登陆、抗登陆、山地进攻实兵实弹演练，为历次规模最大。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_闽南三军联合作战演习_中华人民共和国_19951125\",\"Attr_shitimingcheng\":\"闽南三军联合作战演习\",\"Attr_shijianyingxiang\":\"形成对台\“南北夹击\”高压态势；岛内出现换汇挤兑。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":70,"relevance_score":0.6748046875},{"document":{"text":"{\"entityCode\":\"ENTITY_c2e2bf02ccd23e93ab7f6801e137df5a\",\"entityName\":\"环台联合演训\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"2022-08-04 12:00-08-07 12:00，东部战区在台岛周边六大海空域同步展开联合封控、对海突击、对陆打击、制空作战等多科目演练，并组织远火与常规导弹实弹射击。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_东部战区环台联合演训_中华人民共和国_20220804\",\"Attr_shitimingcheng\":\"环台联合演训\",\"Attr_shijianyingxiang\":\"首次在台岛以东海域设立靶区，岛内股市、汇市下挫；美\“里根\”号航母后撤约200海里。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":17,"relevance_score":0.67431640625},{"document":{"text":"{\"entityCode\":\"ENTITY_bb1f8b315db637afbe7de7d901da5199\",\"entityName\":\"第一次台海危机\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1954年9月3日起，解放军对金门等岛实施大规模炮击；11月击沉\“太平号\”驱逐舰；12月美台签署《共同防御条约》。1955年1月攻占一江山岛，2月国民党军执行\“金刚计划\”撤出大陈岛，8月中美日内瓦大使级会谈落幕。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_第一次台海危机_美国_195412\",\"Attr_shitimingcheng\":\"第一次台海危机\",\"Attr_shijianyingxiang\":\"美台军事同盟公开化；大陆收复浙东全部岛屿；中美首次官方对话渠道建立；台海军事格局重塑。\",\"Attr_biaoqian\":\"台海危机、典型事件\",\"Attr_suoshulingyu\":\"军事/政治\"}}]}"},"index":23,"relevance_score":0.63916015625},{"document":{"text":"{\"entityCode\":\"ENTITY_3823b92d9ea8383093a37faf92e0aad5\",\"entityName\":\"第二次台海危机\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1958年8月23日\—1959年1月7日，因美台强化合作，解放军展开大规模炮击金门及海空封锁，最终形成\“单打双停\”长期炮战模式。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_第二次台海危机_美国_195808\",\"Attr_shitimingcheng\":\"第二次台海危机\",\"Attr_shijianyingxiang\":\"美台联合护航模式出现；大陆确立\“炮击+政治战\”长期策略；台海军事对峙常态化。\",\"Attr_biaoqian\":\"台海危机、典型事件\",\"Attr_suoshulingyu\":\"军事/政治\"}}]}"},"index":62,"relevance_score":0.63720703125},{"document":{"text":"{\"entityCode\":\"ENTITY_a522a2efdcb43948bc448e202f314b7c\",\"entityName\":\"美台共同防御条约\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1954-12-02美台在华盛顿签署《共同防御条约》，正式将台湾及\“双方确认之邻近岛屿\”纳入双边军事保护，并授权美军驻台。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_美台共同防御条约_美国_19541202\",\"Attr_shitimingcheng\":\"美台共同防御条约\",\"Attr_shijianyingxiang\":\"美国对台军事承诺公开化；直接触发大陆后续炮击与夺岛行动；成为危机最直接战略诱因。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"政治\"}}]}"},"index":48,"relevance_score":0.62841796875},{"document":{"text":"{\"entityCode\":\"ENTITY_73d3edfdb43432dba563439955b9559f\",\"entityName\":\"第四次台海危机\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"2022年7月30日\—8月7日，因美众议长佩洛西窜台，解放军在台岛周边展开环台联合演训、导弹实弹射击等反制行动，中美对话机制再度冻结。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_第四次台海危机_美国_202208\",\"Attr_shitimingcheng\":\"第四次台海危机\",\"Attr_shijianyingxiang\":\"中美官方对话通道再次冻结；大陆首次在台岛以东海域设靶区，台海军事对峙升级；岛内股市、汇市下挫。\",\"Attr_biaoqian\":\"台海危机、典型事件\",\"Attr_suoshulingyu\":\"军事/政治\"}}]}"},"index":16,"relevance_score":0.61865234375},{"document":{"text":"{\"entityCode\":\"ENTITY_47968dfce2263baba7d969b2da8ae549\",\"entityName\":\"东海导弹试射演习\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1995-07-21至07-26，二炮向台岛东北澎佳屿海域（距台40海里）连射6枚东风-15，全部命中10海里半径靶区。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_东海导弹试射演习_中华人民共和国_19950721\",\"Attr_shitimingcheng\":\"东海导弹试射演习\",\"Attr_shijianyingxiang\":\"首次对台岛周边进行实弹弹道导弹射击，岛内股市、汇市重挫。\",\"Attr_biaoqian\":\"台海\",\"Attr_suoshulingyu\":\"军事\"}}]}"},"index":53,"relevance_score":0.61474609375},{"document":{"text":"{\"entityCode\":\"ENTITY_e3425c7c29123cf99b0566b22740df94\",\"entityName\":\"第三次台海危机\",\"propertyList\":[{\"propertyCode\":\"基本信息\",\"attributes\":{\"Attr_shijianneirong\":\"1995年7月\—1996年3月，因李登辉访美及台湾首次直选，解放军展开大规模导弹试射与联合登陆演习，美双航母逼近台海，危机最终随演习结束而降温。\",\"Attr_zhanlvefangxiang\":\"台海\",\"Attr_shitibianma\":\"威胁事件_第三次台海危机_美国_199507\",\"Attr_shitimingcheng\":\"第三次台海危机\",\"Attr_shijianyingxiang\":\"美台联合护航模式再现；大陆展示\“导弹+登陆\”威慑力；中美官方对话冻结半年后重启。\",\"Attr_biaoqian\":\"台海危机、典型事件\",\"Attr_suoshulingyu\":\"军事/政治\"}}]}"},"index":91,"relevance_score":0.595703125}],"message":"请求成功！"}
     */
    @Override
    public APIResponse<Object> getEntityFromVectorDBAndRerank(Integer limit, String queryContent, Double minScore, JSONObject filterCollection) {

        //org.json.JSONObject转Map
        Map<String, Object> filterCollectionMap = new HashMap<>();
        if (filterCollection != null){
            filterCollection.keySet().forEach(key -> {
                filterCollectionMap.put(key, filterCollection.get(key));
            });
        }
        /*filterCollection.put("ability_code", entity.getAbilityCode());
        filterCollection.put("twin_code", entity.getTwinCode());*/
        //向量库中实体表名
        String vectorTableName = "digital_twin_entity";
        Object obj = manticoreSearchClientService.compoundQuery(limit, queryContent, "entity_attributes_vector", vectorTableName, filterCollectionMap);
        log.info("向量库查询结果 = {}", JSON.toJSON(obj));

        Map<String, String> attrEntity = new HashMap<>();
        Set<String> idList = new HashSet<>();
        //所有属性值
        List<String> attributes = new ArrayList<>();

        JSONObject object = new JSONObject( obj);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            JSONArray hits = object.getJSONArray("hits");
            for (int i = 0; i < hits.length(); i++) {
                JSONObject hit = hits.getJSONObject(i);
                JSONObject source = hit.getJSONObject("source");
                attributes.add(source.getString("attributes"));
                idList.add(source.getString("entity_id"));
                attrEntity.put(source.getString("attributes"), source.getString("entity_id"));
            }
        }

        String result = manticoreSearchClientService.getReranker(queryContent, attributes);
//            System.out.println("重排序结果："+ result);
        if(result.contains("results")){
            com.alibaba.fastjson.JSONObject resJson = JSON.parseObject(result);
            // 将JSONArray转换为List进行排序
            List<com.alibaba.fastjson.JSONObject> resultsList = new ArrayList<>();
            com.alibaba.fastjson.JSONArray array = resJson.getJSONArray("results");
            for (int i = 0; i < array.size(); i++) {
                com.alibaba.fastjson.JSONObject d = array.getJSONObject(i);
                resultsList.add(d);
            }

            /**
             * 按relevance_score（评分）降序排列（最大的在第一个）
             * 评分0-1之间,越大越精确,空时默认为0.1
             */
            if (minScore == null){
                minScore = 0.1;
            }
            Double finalMinScore = minScore;
            resultsList = resultsList.stream()
                    .filter(j -> j.getDouble("relevance_score") >= finalMinScore)
                    .sorted(Comparator.comparingDouble((com.alibaba.fastjson.JSONObject j) -> j.getDouble("relevance_score")).reversed())
                    .toList();
            log.info("过滤评分>{}并且倒序 重排序结果：{}", minScore, resultsList);

            return APIResponse.success(resultsList);
        }else{
            return APIResponse.failure(-1, result);
        }
    }

    /**
     * 将所有实体保存到manticore
     *
     * @return
     */
    @Override
    public APIResponse<Object> saveAllEntityToManticore(String abilityCode) {
        try {
            //查询所有元素实体
            List<DigitalTwinEntity> elementEntityList = digitalTwinEntityMapper.getAllElementEntity(abilityCode);
            for (DigitalTwinEntity digitalTwinEntity : elementEntityList) {
                digitalTwinSkeletonService.saveEntityToVectorDB(digitalTwinEntity);
            }
        } catch (Exception e) {
            log.error("saveAllEntityToManticore异常,e={}", e);
            return APIResponse.failure(-1, "保存实体异常:"+e);
        }
        return APIResponse.success();
    }

}