package com.zb.kl.nebulagraph.util;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageInfo;
import com.google.common.base.Joiner;
import com.zb.kl.nebulagraph.constant.AttributeEnum;
import com.zb.kl.nebulagraph.constant.EdgeDirectionEnum;
import com.zb.kl.nebulagraph.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringEscapeUtils;

import java.util.List;

@Slf4j
public class NebulaUtil {


    /**
     * @return java.lang.String
     * @Description 查询 spaces/tags/edges
     * @Param [GraphShowAttribute]
     **/
    public static String showAttributes(GraphShowAttribute graphShowAttribute) {

        String showSpaces = "";
        if (AttributeEnum.SPACES.name().equalsIgnoreCase(graphShowAttribute.getAttribute())) {
            showSpaces = String.format("SHOW %s;", graphShowAttribute.getAttribute());
        } else {
            showSpaces = String.format("USE `%s`;SHOW %s;", graphShowAttribute.getSpace(), graphShowAttribute.getAttribute());
        }

        log.info("查询{}-gql语句:{}", graphShowAttribute.getAttribute(), showSpaces);
        return showSpaces;
    }


    /**
     * @return java.lang.String
     * @Description 查询 tag/edge 索引
     * @Param [GraphShowIndex]
     **/
    public static String showIndexes(GraphShowIndex graphShowIndex) {
        String showIndexes = String.format("USE `%s`;SHOW %s INDEXES;", graphShowIndex.getSpace(), graphShowIndex.getAttribute());
        log.info("查询{}-gql语句:{}", graphShowIndex.getAttribute(), showIndexes);
        return showIndexes;
    }

    /**
     * @return java.lang.String
     * @Description 创建空间
     * @Param [graphCreateSpace]
     **/
    public static String createSpace(GraphCreateSpace graphCreateSpace) {
        String createSpace = String.format("CREATE SPACE `%s` (partition_num = %s, replica_factor = %s,vid_type = %s %s) COMMENT = '%s'",
                graphCreateSpace.getSpace(), graphCreateSpace.getPartitionNum(), graphCreateSpace.getReplicaFactor(), graphCreateSpace.getFixedType(),
                graphCreateSpace.getSize(), graphCreateSpace.getComment());
        log.info("创建空间-gql语句:{}", createSpace);
        return createSpace;
    }

    /**
     * @return java.lang.String
     * @Description 删除空间
     * @Param [graphCreateSpace]
     **/
    public static String dropSpace(GraphCreateSpace graphCreateSpace) {
        String dropSpace = String.format("DROP SPACE `%s`", graphCreateSpace.getSpace());
        log.info("删除空间-gql语句:{}", dropSpace);
        return dropSpace;
    }

    /**
     * @return java.lang.String
     * @Description 切换空间
     * @Param [spaceName]
     **/
    public static String useSpace(String spaceName) {
        String useSpace = String.format("USE `%s`;", spaceName);
        log.info("切换空间-gql语句:{}", useSpace);
        return useSpace;
    }

    /**
     * @return java.lang.String
     * @Description 空间信息
     * @Param [spaceName]
     **/
    public static String spaceInfo(String spaceName) {
        String spaceInfo = String.format("DESCRIBE SPACE `%s`;", spaceName);
        log.info("空间信息-gql语句:{}", spaceInfo);
        return spaceInfo;
    }


    /**
     * @return java.lang.String
     * @Description 创建tag
     * @Param [graphCreateTag]
     **/
    public static String createTagEdge(GraphCreateTagEdge graphCreateTagEdge) {
        StringBuffer stringBuffer = new StringBuffer();
        List<PropertyBean> propertyList = graphCreateTagEdge.getPropertyList();
        if (CollectionUtil.isNotEmpty(propertyList)) {
            for (int i = 0; i < propertyList.size(); i++) {

                PropertyBean propertyBean = propertyList.get(i);
                stringBuffer.append(" `" + propertyBean.getPropertyName() + "` " + propertyBean.getPropertyType() + " " +
                        "" + propertyBean.getIsNull() + " " + propertyBean.getDefaultValue() + " COMMENT '" + propertyBean.getPropertyComment() + "' ");
                if (propertyList.size() > 1 && (i + 1) != propertyList.size()) {
                    stringBuffer.append(",");
                }
            }
        }
        String bufferString = stringBuffer.toString();
        log.info("stringBuffer :{}", bufferString);

        String createTag = "USE `" + graphCreateTagEdge.getSpace() + "`;CREATE " + graphCreateTagEdge.getType() + " `" + graphCreateTagEdge.getTagEdgeName() + "` " +
                "( " + bufferString + " )  COMMENT = '" + graphCreateTagEdge.getTagEdgeComment() + "' ";
        log.info("创建Tag or EDGE-gql语句:{}", createTag);
        return createTag;
    }

    /**
     * @return java.lang.String
     * @Description 创建点
     * @Param [graphCreateVertex]
     **/
    public static String createPoint(GraphCreateVertex graphCreateVertex, String vidType) {
        List<Object> tagValueList = graphCreateVertex.getTagValueList();
        StringBuffer stringBuffer = getStringBuffer(tagValueList);
        String bufferString = stringBuffer.toString();
        log.info("stringBuffer :{}", bufferString);

        StringBuffer stringBufferTagList = new StringBuffer();
        List<String> tagList = graphCreateVertex.getTagList();
        if (CollectionUtil.isNotEmpty(tagList)) {
            for (int i = 0; i < tagList.size(); i++) {
                String tagPropertyName = tagList.get(i);
                stringBufferTagList.append(" `" + tagPropertyName + "` ");
                if (tagList.size() > 1 && (i + 1) != tagList.size()) {
                    stringBufferTagList.append(",");
                }
            }
        }
        Object pointKey = graphCreateVertex.getPointKey();
        if (vidType.contains("STRING")) {
            pointKey = "'" + StringEscapeUtils.unescapeHtml(pointKey.toString()) + "'";
        }

        String createPoint = String.format("USE `%s`;INSERT VERTEX `%s`(%s) VALUES %s: (" + bufferString + ");"
                , graphCreateVertex.getSpace(), graphCreateVertex.getTagName(), stringBufferTagList,
                pointKey);
        log.info("创建vertex-gql语句:{}", createPoint);
        return createPoint;
    }

    /**
     * @return java.lang.String
     * @Description 删除属性
     * @Param [graphCreatePoint]
     **/
    public static String dropAttribute(GraphDropAttribute graphDropAttribute) {
        String dropAttribute = String.format("USE `%s`;DROP %s IF EXISTS `%s`;", graphDropAttribute.getSpace(), graphDropAttribute.getAttribute(), graphDropAttribute.getAttributeName());
        log.info("删除属性-gql语句:{}", dropAttribute);
        return dropAttribute;
    }

    /**
     * @return java.lang.String
     * @Description 删除索引
     * @Param [graphDropAttribute]
     **/
    public static String dropIndex(GraphDropAttribute graphDropAttribute) {
        String dropIndex = String.format("USE `%s`;DROP %s INDEX IF EXISTS `%s`;", graphDropAttribute.getSpace(), graphDropAttribute.getAttribute(), graphDropAttribute.getAttributeName());
        log.info("删除索引-gql语句:{}", dropIndex);
        return dropIndex;
    }

    /**
     * @return java.lang.String
     * @Description 增加某个属性的 子属性
     * @Param [graphAddAttribute]
     *
     * ALTER TAG t1 ADD (
     *   p5 double NOT NULL DEFAULT 0.4 COMMENT 'p5',
     *   p6 int32 DEFAULT 0 COMMENT 'p6',
     *   p7 fixed_string(20) COMMENT 'p7'
     * )
     **/
    public static String addAttributeProperties(GraphAddAttributes graphAddAttributes) {
        List<PropertyBean> propertyList = graphAddAttributes.getPropertyList();
        StringBuilder propertiesBuilder = new StringBuilder();
        if (CollectionUtil.isNotEmpty(propertyList)) {
            for (int i = 0; i < propertyList.size(); i++) {
                PropertyBean propertyBean = propertyList.get(i);
                //propertyList.add(new PropertyBean("entityCode", "string", "孪生体实体code", "NOT NULL", "NULL"));
                propertiesBuilder.append(" ")
                        .append(propertyBean.getPropertyName()).append(" ")
                        .append(propertyBean.getPropertyType()).append(" ")
                        .append(propertyBean.getIsNull()).append(" ")
                        .append(propertyBean.getDefaultValue())
                        .append(" COMMENT '").append(propertyBean.getPropertyComment()).append("'");
                if (i < propertyList.size() - 1) {
                    propertiesBuilder.append(",\n  ");
                }
            }
        }

        String addAttributeProperties = String.format("USE `%s`;ALTER %s `%s` ADD (\n  %s\n);"
                , graphAddAttributes.getSpace(), graphAddAttributes.getAttribute(), graphAddAttributes.getAttributeName(),
                propertiesBuilder.toString());
        log.info("给TAG增加字段-gql语句:{}", addAttributeProperties);
        return addAttributeProperties;
    }

    /**
     * @Description 批量增加某个属性的 子属性
     * @Param [graphAddAttribute]
     **/
    public static String addAttributeProperty(GraphAddAttribute graphAddAttribute) {
        String addAttributeProperty = String.format("USE `%s`;ALTER %s `%s` ADD (`%s` %s %s %s %s);"
                , graphAddAttribute.getSpace(), graphAddAttribute.getAttribute(), graphAddAttribute.getAttributeName(),
                graphAddAttribute.getPropertyName(), graphAddAttribute.getPropertyType(),
                graphAddAttribute.getIsNull(), graphAddAttribute.getDefaultValue(), graphAddAttribute.getCommon());
        log.info("增加某个属性的 子属性 -gql语句:{}", addAttributeProperty);
        return addAttributeProperty;
    }


    /**
     * @return java.lang.String
     * @Description 删除某个属性的子属性
     * @Param [graphDelAttribute]
     **/
    public static String delAttributeProperty(GraphDelAttribute graphDelAttribute) {

        StringBuffer stringBuffer = new StringBuffer();
        List<String> propertyNameList = graphDelAttribute.getPropertyNameList();
        for (int i = 0; i < propertyNameList.size(); i++) {
            String value = propertyNameList.get(i);
            stringBuffer.append("`" + value + "`");
            if (propertyNameList.size() > 1 && (i + 1) != propertyNameList.size()) {
                stringBuffer.append(",");
            }
        }

        String delAttributeProperty = String.format("USE `%s`; ALTER %s `%s` DROP (%s);"
                , graphDelAttribute.getSpace(), graphDelAttribute.getAttribute(),
                graphDelAttribute.getAttributeName(), stringBuffer);
        log.info("删除某个属性的 子属性 -gql语句:{}", delAttributeProperty);
        return delAttributeProperty;
    }

    /**
     * @return java.lang.String
     * @Description 查询属性的 子属性列表
     * @Param [graphShowInfo]
     **/
    public static String showAttributeInfo(GraphShowInfo graphShowInfo) {
        String showAttributeProperty = String.format("USE `%s`; DESCRIBE %s `%s`;"
                //String delAttributeProperty = String.format("USE `%s`; SHOW CREATE %s `%s`;"
                , graphShowInfo.getSpace(), graphShowInfo.getAttribute(), graphShowInfo.getAttributeName());
        log.info("查询属性的子属性列表 -gql语句:{}", showAttributeProperty);
        return showAttributeProperty;
    }

    /**
     * @return java.lang.String
     * @Description 根据某个空间下的tag标签查询所有的vertex点
     * @Param [tagList, space] 标签集合, 空间名称
     **/
    public static String queryMatch(List<String> tagList, String space) {
        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < tagList.size(); i++) {
            String tag = tagList.get(i);
            stringBuffer.append("MATCH (v:`" + tag + "`) RETURN v limit " + Integer.MAX_VALUE + "");
            if (tagList.size() > 1 && (i + 1) != tagList.size()) {
                stringBuffer.append(" UNION ");
            }
        }
        String bufferString = stringBuffer.toString();
        log.info("bufferString: {}", bufferString);
        String queryMatch = String.format("USE `%s`; " + bufferString + "", space);
        log.info("match查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }

    public static String queryMatch(String space) {
        String queryMatch = String.format("USE `%s`; match (v) return v limit " + Integer.MAX_VALUE + ";", space);
        log.info("match查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }

    public static String queryMatchLimit(String space) {
        String queryMatch = String.format("USE `%s`; match (v) return v limit 100 ;", space);
        log.info("match查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }


    /**
     * @return java.lang.String
     * @Description 点删除
     * @Param [graphDeleteVertex]
     **/
    public static String deleteVertex(GraphDeleteVertex graphDeleteVertex, String vidType) {

        Object vid = graphDeleteVertex.getVid();
        if (vidType.contains("STRING")) {
            vid = "'" + vid.toString() + "'";
        }
        String deleteVertex = String.format("USE `%s`; DELETE VERTEX %s;", graphDeleteVertex.getSpace(), vid);
        log.info("vertex点删除 -gql语句:{}", deleteVertex);
        return deleteVertex;
    }


    /**
     * @return java.lang.String
     * @Description vertex点删除后删除出入边
     * @Param [graphDeleteVertex]
     **/
    public static String deleteVertexEdge(GraphDeleteVertex graphDeleteVertex, String vidType) {
        Object vid = graphDeleteVertex.getVid();
        if (vidType.contains("STRING")) {
            vid = "'" + vid.toString() + "'";
        }
        String deleteVertexEdge = String.format("USE `%s`; DELETE VERTEX %s WITH EDGE;", graphDeleteVertex.getSpace(), vid);
        log.info("vertex点删除后删除出入边 -gql语句:{}", deleteVertexEdge);
        return deleteVertexEdge;
    }


    /**
     * @return java.lang.String
     * @Description 插入边(绑两点之的关系)
     * @Param [graphInsertEdge]
     **/
    public static String insertEdge(GraphInsertEdge graphInsertEdge, String vidType) {
        List<Object> edgeValueList = graphInsertEdge.getEdgeValueList();
        StringBuffer stringBuffer = getStringBuffer(edgeValueList);
        String bufferString = stringBuffer.toString();
        log.info("stringBuffer :{}", bufferString);

        Object srcVid = graphInsertEdge.getSrcVid();
        Object dstVid = graphInsertEdge.getDstVid();

        if (vidType.contains("STRING")) {
            srcVid = "'" + srcVid.toString() + "'";
            dstVid = "'" + dstVid.toString() + "'";
        }

        StringBuffer stringBufferEdge = new StringBuffer();
        for (String edge : graphInsertEdge.getEdgeList()) {
            stringBufferEdge.append("`").append(edge).append("`").append(",");
        }
        String str = stringBufferEdge.toString();
        String rank = StrUtil.isNotEmpty(graphInsertEdge.getRank())?graphInsertEdge.getRank():"0";

        //String insertEdge = String.format("USE `%s`; INSERT EDGE IF NOT EXISTS `%s` (%s) VALUES %s->%s@"+rank+":( %s );"
        //不加IF NOT EXISTS,这样有了时会更新关系
        String insertEdge = String.format("USE `%s`; INSERT EDGE`%s` (%s) VALUES %s->%s@"+rank+":( %s );"
                , graphInsertEdge.getSpace(), graphInsertEdge.getEdgeName(), StrUtil.isNotBlank(str) ? str.substring(0, str.length() - 1) : "",
                srcVid, dstVid, bufferString);
        log.info("插入边 -gql语句:{}", insertEdge);
        return insertEdge;
    }

    /**
     * @return java.lang.StringBuffer
     * @Description 获取一个拼接好的字符串 "n1", 1
     * @Param [edgeValueList]
     **/
    private static StringBuffer getStringBuffer(List<Object> edgeValueList) {
        StringBuffer stringBuffer = new StringBuffer();
        if (CollectionUtil.isNotEmpty(edgeValueList)) {
            //stringBuffer.append("(");
            for (int i = 0; i < edgeValueList.size(); i++) {
                Object value = edgeValueList.get(i);
                if (value instanceof String) {
                    stringBuffer.append("'").append(StringEscapeUtils.unescapeHtml((String) value)).append("'");
                } else {
                    stringBuffer.append(value);
                }
                if (edgeValueList.size() > 1 && (i + 1) != edgeValueList.size()) {
                    stringBuffer.append(",");
                }
            }
            //stringBuffer.append(")");
        }
        return stringBuffer;
    }

    /**
     * @return java.lang.String
     * @Description 删除tag
     * @Param [graphDeleteEdge]
     **/
    public static String dropTag(GraphDropTag graphDropTag) {
        String dropTag = String.format("USE `%s`; DROP TAG `%s`;"
                , graphDropTag.getSpace(), graphDropTag.getTagName());
        log.info("删除tag -gql语句:{}", dropTag);
        return dropTag;
    }

    /**
     * @return java.lang.String
     * @Description 删除edge
     * @Param [graphDeleteEdge]
     **/
    public static String dropEdge(GraphDropEdge graphDropEdge) {
        String dropEdge = String.format("USE `%s`; DROP EDGE `%s`;"
                , graphDropEdge.getSpace(), graphDropEdge.getEdgeName());
        log.info("删除edge -gql语句:{}", dropEdge);
        return dropEdge;
    }

    /**
     * @return java.lang.String
     * @Description 删除边, 解除点的绑定关系
     * @Param [graphDeleteEdge]
     **/
    public static String deleteEdge(GraphDeleteEdge graphDeleteEdge, String vidType) {

        Object srcVid = graphDeleteEdge.getSrcVid();
        Object dstVid = graphDeleteEdge.getDstVid();
        if (vidType.contains("STRING")) {
            srcVid = "'" + srcVid.toString() + "'";
            dstVid = "'" + dstVid.toString() + "'";
        }
        int rank = StrUtil.isNotEmpty(graphDeleteEdge.getRank()) ? Integer.parseInt(graphDeleteEdge.getRank()) : 0;
        //DELETE EDGE knowledge_ENTITY_KnowledgeGraph "ENTITY_2025nian3yueyinduduizhongguoEVzhengshoufanb"->"ENTITY_2025nian7yueyindujujuezhongguo5Gshebei"@1;
        String deleteEdge = String.format("USE `%s`; DELETE EDGE `%s` %s -> %s @%s;"
                , graphDeleteEdge.getSpace(), graphDeleteEdge.getEdgeName(), srcVid, dstVid, rank);
        log.info("删除边 -gql语句:{}", deleteEdge);
        return deleteEdge;
    }

    /**
     * @return java.lang.String
     * @Description 查询创建的边
     * @Param [graphSpace]
     **/
    public static String listEdge(GraphSpace graphSpace) {
        String listEdge = String.format("USE `%s`;MATCH ()-[e]->()RETURN e LIMIT " + Integer.MAX_VALUE + " ;", graphSpace.getSpace());
        log.info("查询创建的边 -gql语句:{}", listEdge);
        return listEdge;
    }

    /**
     * @return java.lang.String
     * @Description 扩展查询
     * @Param [graphExpand]
     **/
    public static String expandQuery(GraphExpand graphExpand, String vidType) {
        StringBuffer stringBuffer = new StringBuffer();
        List<String> edgeList = graphExpand.getEdgeList();
        for (int i = 0; i < edgeList.size(); i++) {
            String edge = edgeList.get(i);
            stringBuffer.append(":");
            stringBuffer.append("`").append(edge).append("`");
            if (edgeList.size() > 1 && (i + 1) != edgeList.size()) {
                stringBuffer.append("|");
            }
        }
        String bufferString = stringBuffer.toString();
        log.info("bufferString:{}", bufferString);

        List<String> leftAndRight = EdgeDirectionEnum.getLeftAndRight(graphExpand.getDirection());

        String expandQuery = String.format("USE `%s`;MATCH p=(v) %s- [e " + bufferString + " * %s %s]-%s (v2) WHERE id(v) IN [%s]  %s RETURN p LIMIT " + graphExpand.getResultSize() + ";",
                graphExpand.getSpace(), leftAndRight.get(0), graphExpand.getStepStart(), graphExpand.getStepEndResult(), leftAndRight.get(1), graphExpand.getVidList(vidType), StringEscapeUtils.unescapeHtml(graphExpand.getCondition()));
        log.info("扩展查询 -gql语句:{}", expandQuery);
        return expandQuery;
    }

    /**
     * @return java.lang.String
     * @Description 子图查询
     * @Param [graphExpand]
     **/
    public static String subgraphQuery(GraphExpand graphExpand, String vidType) {
        String direction = EdgeDirectionEnum.getDirection(graphExpand.getDirection());
        String expandQuery = String.format("USE `%s`;GET SUBGRAPH %s STEPS FROM %s %s %s YIELD VERTICES AS `vertices_`, EDGES AS `edges_`;",
                graphExpand.getSpace(), graphExpand.getStepStart(), graphExpand.getVidList(vidType), direction, Joiner.on(",").join(graphExpand.getEdgeList()));
        log.info("扩展查询 -gql语句:{}", expandQuery);
        return expandQuery;
    }

    /**
     * @return java.lang.String
     * @Description 根据tag标签查询点
     * @Param [graphVertexTatsQuery]
     **/
    public static String vertexTagsQuery(GraphVertexTatsQuery graphVertexTatsQuery, String vidType) {

        String tag = "";
        if (StrUtil.isNotBlank(graphVertexTatsQuery.getTag())) {
            tag = ":`" + graphVertexTatsQuery.getTag() + "`";
        }

        Object pointKey = graphVertexTatsQuery.getPointKey();
        if (ObjectUtil.isNotNull(pointKey)) {
            //字段类型为字符串时加上引号
            if (vidType.contains("STRING")) {
                pointKey = "WHERE id(v) IN ['" + pointKey.toString() + "']";
            } else {
                pointKey = "WHERE id(v) IN [" + pointKey.toString() + "]";
            }
        } else {
            pointKey = "";
        }

        String vertexTagsQuery = String.format("USE `%s`;MATCH p=(v %s) %s return v limit " + Integer.MAX_VALUE + ";",
                graphVertexTatsQuery.getSpace(), tag, pointKey);
        log.info("根据tag标签查询点 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    public static String vertexTagsQueryPage(GraphVertexTatsQuery graphVertexTatsQuery, String vidType) {

        int skip = (graphVertexTatsQuery.getPageNum() - 1) * graphVertexTatsQuery.getPageSize();
        String tag = "";
        if (StrUtil.isNotBlank(graphVertexTatsQuery.getTag())) {
            tag = ":`" + graphVertexTatsQuery.getTag() + "`";
        }

        Object pointKey = graphVertexTatsQuery.getPointKey();
        if (ObjectUtil.isNotNull(pointKey)) {
            if (vidType.contains("STRING")) {
                pointKey = "WHERE id(v) IN ['" + pointKey.toString() + "']";
            } else {
                pointKey = "WHERE id(v) IN [" + pointKey.toString() + "]";
            }
        } else {
            pointKey = "";
        }

        String vertexTagsQuery = String.format("USE `%s`;MATCH p=(v %s) %s return v SKIP " + skip + " limit " + graphVertexTatsQuery.getPageSize() + ";",
                graphVertexTatsQuery.getSpace(),//Joiner.on(":").join(graphVertexTatsQuery.getTagList()));
                tag, pointKey);
        log.info("根据tag标签分页查询点 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * 根据本体code查询本体下所有实体
     * MATCH (v:twin_entity_DT_EVENT)
     * RETURN
     *   v,v.PROP_shijian_Info.Attr_shijian AS orderColumn
     * ORDER BY orderColumn DESC
     * SKIP 2
     * LIMIT 12;
     * @return java.lang.String
     * @Description 根据twinCode查询点
     * @Param [spaceName, twinCode, sortBy, sortOrder, pageNum, pageSize]
     **/
    public static String getEntityDataByTwinCode(String spaceName, String twinCode, String sortBy, String sortOrder, int pageNum, int pageSize) {

        int skip = (pageNum - 1) * pageSize;
        String tag = "";
        tag = "twin_entity_" + twinCode;
        /**
         * MATCH p=(v :twin_entity_DT_2018262383)
         * return v,v.twin_entity_DT_2018262383.PROP_generalPropertyCode·Attr_jutishijian AS orderColumn
         * ORDER BY orderColumn ASC
         *  SKIP 0 limit 100
         */
        String vertexTagsQuery = String.format("USE `%s`;MATCH p=(v:%s) return v,v."+tag+"."+sortBy+" AS orderColumn ORDER BY orderColumn "
                +sortOrder+" SKIP " + skip + " limit " + pageSize + ";",
                spaceName,
                tag);
        log.info("根据本体code查询本体下所有实体 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * @return java.lang.String
     * @Description 根据tag标签属性查询点
     * @Param [graphVertexTatAttributeQuery]
     **/
    public static String vertexTagAttributeQuery(GraphVertexTatAttributeQuery graphVertexTatAttributeQuery) {
        String vertexTagsQuery = String.format("USE `%s`;match p=(v:`%s`) %s return v limit " + graphVertexTatAttributeQuery.getResultSize() + ";"
                , graphVertexTatAttributeQuery.getSpace(), graphVertexTatAttributeQuery.getTag(), graphVertexTatAttributeQuery.getCondition());
        log.info("根据tag标签属性查询点 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }


    /**
     * @return java.lang.String
     * @Description 创建索引
     * @Param [graphCreateIndex]
     **/
    public static String createIndex(GraphCreateIndex graphCreateIndex) {
        List<String> propertyList = CollectionUtil.newArrayList();
        for (AttributeBean attributeBean : graphCreateIndex.getAttributeBeanList()) {
            propertyList.add(attributeBean.getPropertyName());
        }
        String createIndex = String.format("USE `%s`;CREATE %s INDEX IF NOT EXISTS `%s` on `%s`(%s) COMMENT '%s';"
                , graphCreateIndex.getSpace(), graphCreateIndex.getType(), graphCreateIndex.getIndexName(), graphCreateIndex.getTagEdgeName(),
                Joiner.on(",").join(propertyList), graphCreateIndex.getComment());
        log.info("创建索引-gql语句:{}", createIndex);
        return createIndex;
    }

    public static String createFullIndex(GraphCreateIndex graphCreateIndex) {
        List<String> propertyList = CollectionUtil.newArrayList();
        for (AttributeBean attributeBean : graphCreateIndex.getAttributeBeanList()) {
            propertyList.add(attributeBean.getPropertyName());
        }
        String vertexTagsQuery = String.format("USE `%s`;CREATE FULLTEXT %s INDEX nebula_index_" + RandomUtil.randomNumbers(4) + " ON `%s`(name)"
                , graphCreateIndex.getSpace(), graphCreateIndex.getType(), graphCreateIndex.getTagEdgeName());
        log.info("创建全文索引 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * @return java.lang.String
     * @Description 属性详细信息
     * @Param [graphShowInfo]
     **/
    public static String showCreateAttributeInfo(GraphShowInfo graphShowInfo) {
        String showCreateAttributeInfo = String.format("USE `%s`; SHOW CREATE %s `%s`;"
                , graphShowInfo.getSpace(), graphShowInfo.getAttribute(), graphShowInfo.getAttributeName());
        log.info("查询属性的详细信息 -gql语句:{}", showCreateAttributeInfo);
        return showCreateAttributeInfo;
    }

    public static String showAttributePage(GraphPageAttribute graphPageAttribute) {

        int skip = (graphPageAttribute.getPageNum() - 1) * graphPageAttribute.getPageSize();
        if (AttributeEnum.TAGS.name().equalsIgnoreCase(graphPageAttribute.getAttribute())) {
            String showAttributePage = String.format("USE `%s`; MATCH (v) RETURN v SKIP %s LIMIT %s;"
                    , graphPageAttribute.getSpace(), skip, graphPageAttribute.getPageSize());
            log.info("查询tag分页 -gql语句:{}", showAttributePage);
            return showAttributePage;
        }

        if (AttributeEnum.EDGES.name().equalsIgnoreCase(graphPageAttribute.getAttribute())) {
            String showAttributePage = String.format("USE `%s`;MATCH ()-[e]->() RETURN e SKIP %s LIMIT %s;"
                    , graphPageAttribute.getSpace(), skip, graphPageAttribute.getPageSize());
            log.info("查询edge分页 -gql语句:{}", showAttributePage);
            return showAttributePage;
        }
        return "";
    }

    public static <T> PageInfo<T> startPage(List<T> list, Integer pageNum, Integer pageSize) {
        //创建Page类
        Page page = new Page(pageNum, pageSize);
        //为Page类中的total属性赋值
        page.setTotal(list.size());
        //计算当前需要显示的数据下标起始值
        int startIndex = (pageNum - 1) * pageSize;
        int endIndex = Math.min(startIndex + pageSize, list.size());
        //从链表中截取需要显示的子链表，并加入到Page
        page.addAll(list.subList(startIndex, endIndex));
        //以Page创建PageInfo
        PageInfo pageInfo = new PageInfo<>(page);
        return pageInfo;
    }

    /**
     * @return java.lang.String
     * @Description 修改点tag标签属性的值
     * @Param [graphUpdateVertex]
     **/
    public static String updateVertex(GraphUpdateVertex graphUpdateVertex, String vidType) {

        List<String> tagList = graphUpdateVertex.getTagList();
        List<Object> tagValueList = graphUpdateVertex.getTagValueList();
        if (tagList.size() != tagValueList.size()) {
            return "";
        }
        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < tagList.size(); i++) {
            String tag = tagList.get(i);
            Object tagValue = tagValueList.get(i);
            stringBuffer.append("`").append(tag).append("`").append(" = ");
            if (tagValue instanceof String) {
                //时间类型不要加引号datetime('2025-09-24 18:15:07.000')
                if (tagValue.toString().contains("datetime(")){
                    stringBuffer.append(tagValue);
                }else{
                    stringBuffer.append("'").append(tagValue).append("'");
                }
            } else {
                stringBuffer.append(tagValue);
            }
            if (tagList.size() > 1 && (i + 1) != tagList.size()) {
                stringBuffer.append(",");
            }
        }

        Object pointKey = graphUpdateVertex.getPointKey();
        if (vidType.contains("STRING")) {
            pointKey = "'" + pointKey.toString() + "'";
        }

        String updateVertex = String.format("USE `%s`; UPDATE VERTEX ON `%s` %s  SET %s;"
                , graphUpdateVertex.getSpace(), graphUpdateVertex.getTagName(), pointKey, stringBuffer);
        log.info("修改点VERTEX-gql语句:{}", updateVertex);
        return updateVertex;
    }

    /**
     * @return java.lang.String
     * @Description 分页查询创建的边
     * @Param [graphPageEdge]
     **/
    public static String getEdgePage(GraphPageEdge graphPageEdge) {
        String edge = "";
        if (StrUtil.isNotBlank(graphPageEdge.getEdge())) {
            edge = ":`" + graphPageEdge.getEdge() + "`";
        }
        int skip = (graphPageEdge.getPageNum() - 1) * graphPageEdge.getPageSize();
        // RETURN properties(a) as startTag,properties(b) as endTag,e
        String edgePage = String.format("USE `%s`;MATCH (a)-[e %s]-(b) RETURN properties(a) as startTag,properties(b) as endTag,e " +
                " SKIP " + skip + " LIMIT " + graphPageEdge.getPageSize() + " ;", graphPageEdge.getSpace(), edge);
        log.info("分页查询创建的边 -gql语句:{}", edgePage);
        return edgePage;
    }

    /**
     * @Description 分页查询创建的边
     * @param graphPageEdge
     * @return
     */
    public static String getEdgePageByVidAndRelationProps(GraphPageEdge graphPageEdge) {
        String edge = "";
        if (StrUtil.isNotBlank(graphPageEdge.getEdge())) {
            edge = ":`" + graphPageEdge.getEdge() + "`";
        }
        int skip = (graphPageEdge.getPageNum() - 1) * graphPageEdge.getPageSize();
        // RETURN properties(a) as startTag,properties(b) as endTag,e
        String edgePage = String.format("USE `%s`;MATCH (a)-[e %s]-(b) RETURN properties(a) as startTag,properties(b) as endTag,e " +
                " SKIP " + skip + " LIMIT " + graphPageEdge.getPageSize() + " ;", graphPageEdge.getSpace(), edge);
        log.info("分页查询创建的边 -gql语句:{}", edgePage);
        return edgePage;
    }

    /**
     * @param edgeName
     * @param whereCondition
     * @return
     * @Description 查询EDGE表总条数
     */
    public static String getEdgeCountNgql(String spaceName, String edgeName, String whereCondition) {
        String edge = "";
        if (StrUtil.isNotBlank(edgeName)) {
            edge = ":`" + edgeName + "`";
        }
        String edgeCount;
        if (StrUtil.isNotEmpty(whereCondition)){
            edgeCount = String.format("USE `%s`;MATCH (a)-[e %s]-(b) WHERE 1==1 %s RETURN COUNT(e);", spaceName, edge, whereCondition);
        }else{
            edgeCount = String.format("USE `%s`;MATCH (a)-[e %s]->(b) %s RETURN COUNT(e);", spaceName, edge, whereCondition);
        }
        log.info("查询边数据总数 -gql语句:{}", edgeCount);
        return edgeCount;
    }

    /**
     * @return java.lang.String
     * @Description 分页查询创建的边
     * @Param [graphPageEdge]
     **/
    public static String edgePageWithVid(GraphPageEdge graphPageEdge) {
        String edge = "";
        if (StrUtil.isNotBlank(graphPageEdge.getEdge())) {
            edge = ":`" + graphPageEdge.getEdge() + "`";
        }
        int skip = (graphPageEdge.getPageNum() - 1) * graphPageEdge.getPageSize();
        String edgePage;
        if (StrUtil.isBlank(graphPageEdge.getVid())) {
            edgePage = String.format("USE `%s`;MATCH ()-[e %s]->()RETURN e SKIP " + skip +
                    " LIMIT " + graphPageEdge.getPageSize() + " ;", graphPageEdge.getSpace(), edge);
        } else {
            edgePage = String.format("USE `%s`;MATCH (m)-[e %s]->(n)  where id(m)=='%s' RETURN e " +
                    "UNION MATCH (m)-[e %s]->(n)  where id(n)=='%s' RETURN e SKIP " + skip +
                    " LIMIT " + graphPageEdge.getPageSize() + " ;", graphPageEdge.getSpace(), edge, graphPageEdge.getVid(), edge, graphPageEdge.getVid());
        }
        log.info("分页查询创建的边 -gql语句:{}", edgePage);
        return edgePage;
    }


    /**
     * @return java.lang.String
     * @Description 点的分页查询
     * @Param [graphSpace]
     **/
    public static String vertexPage(GraphSpace graphSpace) {
        int skip = (graphSpace.getPageNum() - 1) * graphSpace.getPageSize();
        String queryMatch = String.format("USE `%s`; match (v) return v skip " + skip + " limit " + graphSpace.getPageSize() + ";", graphSpace.getSpace());
        log.info("点的分页查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }

    /**
     * @return java.lang.String
     * @Description 关系编辑
     * @Param [graphUpdateEdge]
     **/
    public static String updateEdge(GraphUpdateEdge graphUpdateEdge, String vidType) {
        List<String> edgeList = graphUpdateEdge.getEdgeList();
        List<Object> edgeValueList = graphUpdateEdge.getEdgeValueList();
        if (edgeList.size() != edgeValueList.size()) {
            return "";
        }
        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < edgeList.size(); i++) {
            String tag = edgeList.get(i);
            Object tagValue = edgeValueList.get(i);
            stringBuffer.append("`").append(tag).append("`").append(" = ");
            if (tagValue instanceof String) {
                stringBuffer.append("'").append(tagValue).append("'");
            } else {
                stringBuffer.append(tagValue);
            }
            if (edgeList.size() > 1 && (i + 1) != edgeList.size()) {
                stringBuffer.append(",");
            }
        }

        Object srcVid = graphUpdateEdge.getSrcVid();
        Object dstVid = graphUpdateEdge.getDstVid();

        if (vidType.contains("STRING")) {
            srcVid = "'" + srcVid.toString() + "'";
            dstVid = "'" + dstVid.toString() + "'";
        }

        String updateVertex = String.format("USE `%s`; UPDATE EDGE ON `%s` %s -> %s@0 SET %s;"
                , graphUpdateEdge.getSpace(), graphUpdateEdge.getEdgeName(), srcVid, dstVid
                , stringBuffer);
        log.info("关系编辑 -gql语句:{}", updateVertex);
        return updateVertex;
    }


    /**
     * @return java.lang.String
     * @Description 根据tag标签属性查询点
     * @Param [graphVertexTatAttributeQuery]
     **/
    public static String vertexAskQueryAnalysis(String tagName, String name) {
        String vertexTagsQuery = String.format("match p=(v:`%s`)-[e]-(v2) where v.`%s`.`name` CONTAINS '%s' return nodes(p),relationships(p) "
                , tagName, tagName, name);
        log.info("根据tag标签属性查询点 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }
    //public static String vertexAskQueryAnalysis(String tagName, List<String> ids) {
    //    String vertexTagsQuery = String.format("match p=(v:`%s`)-[e]-(v2) where id(v2) in %s return nodes(p),relationships(p)"
    //        , tagName,JSONUtil.toJsonStr(ids),tagName,JSONUtil.toJsonStr(ids));
    //    log.info("根据tag标签属性查询点 -gql语句:{}", vertexTagsQuery);
    //    return vertexTagsQuery;
    //}

    public static String vertexAskQuery(String tagName, String name) {
        String vertexTagsQuery = String.format("match p=(v:`%s`) where v.`%s`.`name` CONTAINS '%s' return nodes(p),relationships(p) "
                , tagName, tagName, name);
        log.info("根据tag标签属性查询点 -gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * 根据条件查询边
     *
     * @return java.lang.String
     * @Param [graphPageEdge]
     **/
    public static String edgeCondition(GraphPageEdge graphPageEdge) {
        String edge = "";
        if (StrUtil.isNotBlank(graphPageEdge.getEdge())) {
            edge = ":`" + graphPageEdge.getEdge() + "`";
        }

        String edgeCondition = "";
        if (StrUtil.isBlank(graphPageEdge.getVid())) {
            edgeCondition = String.format("USE `%s`;MATCH ()-[e %s]->() RETURN e limit " + Integer.MAX_VALUE + ";", graphPageEdge.getSpace(), edge);
        } else {
            edgeCondition = String.format("USE `%s`;MATCH (m)-[e %s]->(n)  where id(m)=='%s' RETURN e " +
                    "UNION MATCH (m)-[e %s]->(n)  where id(n)=='%s' RETURN e LIMIT " +
                    Integer.MAX_VALUE + ";", graphPageEdge.getSpace(), edge, graphPageEdge.getVid(), edge, graphPageEdge.getVid());
        }
        log.info("根据条件查询边 -gql语句:{}", edgeCondition);
        return edgeCondition;
    }

    /**
     * 查询索引详情
     *
     * @return java.lang.String
     * @Param [graphShowInfo]
     **/
    public static String infoIndex(GraphShowInfo graphShowInfo) {
        String infoIndex = String.format("USE `%s`; DESCRIBE %s INDEX `%s`;", graphShowInfo.getSpace()
                , graphShowInfo.getAttribute(), graphShowInfo.getAttributeName());
        log.info("查询索引的详细信息 -gql语句:{}", infoIndex);
        return infoIndex;
    }

    /**
     * 重建全文索引
     *
     * @return java.lang.String
     * @Param [space]
     **/
    public static String rebuildFullIndex(String space) {
        return "USE `" + space + "`;REBUILD FULLTEXT INDEX;";
    }


    /**
     * 全文索引查询
     *
     * @return java.lang.String
     * @Param [tag, word]
     **/
    public static String fullQuery(String tag, String word) {
        String fullQuery = String.format("LOOKUP ON `%s` WHERE WILDCARD(`%s`.name, \"*%s*\") YIELD id(vertex)"
                , tag, tag, word);
        return fullQuery;
    }

    /**
     * 根据id集合查询 数据
     *
     * @return java.lang.String
     * @Param [space, idList]
     **/
    public static String queryMatchVertex(String space, List<?> idList) {
        String queryMatch = String.format("USE `%s`; match (v)  WHERE id(v) IN %s RETURN v;"
                , space, JSONUtil.toJsonStr(idList));
        log.info("match查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }


    /**
     * 路径查询
     *
     * @return java.lang.String
     * @Param [graphVertexPathQuery, vidType]
     **/
    public static String findPath(GraphVertexPathQuery graphVertexPathQuery, String vidType) {

        List<Object> srcVidList = graphVertexPathQuery.getSrcVid();
        List<Object> dstVidList = graphVertexPathQuery.getDstVid();
        String srcVid = "";
        String dstVid = "";
        if (vidType.contains("STRING")) {
            for (Object id : srcVidList) {
                srcVid += "\"" + id.toString() + "\"" + ",";
            }
            for (Object id : dstVidList) {
                dstVid += "\"" + id.toString() + "\"" + ",";
            }
        }

        String queryMatch = String.format("USE `%s`; FIND %s PATH WITH PROP FROM %s TO %s OVER %s %s %s UPTO %s STEPS YIELD path AS p | limit %s;"
                , graphVertexPathQuery.getSpace(), graphVertexPathQuery.getPathType(), srcVid.substring(0, srcVid.length() - 1)
                , dstVid.substring(0, dstVid.length() - 1)
                , graphVertexPathQuery.getEdgeList(), graphVertexPathQuery.getDirect(), StringEscapeUtils.unescapeHtml(graphVertexPathQuery.getCondition())
                , graphVertexPathQuery.getStep(), graphVertexPathQuery.getResultSize());
        log.info("match查询 -gql语句:{}", queryMatch);
        return queryMatch;
    }

    /**
     * 增加监听
     *
     * @return java.lang.String
     * @Param [graphCreateIndex, listenerHost]
     **/
    public static String addListener(GraphCreateIndex graphCreateIndex, String listenerHost) {
        String addListener = String.format("USE `%s`; ADD LISTENER ELASTICSEARCH %s;"
                , graphCreateIndex.getSpace(), listenerHost);
        log.info("增加监听 -gql语句:{}", addListener);
        return addListener;
    }

    /**
     * 获取监听
     *
     * @return java.lang.String
     * @Param [graphCreateIndex]
     **/
    public static String showListener(GraphCreateIndex graphCreateIndex) {
        return "USE " + graphCreateIndex.getSpace() + ";SHOW LISTENER;";
    }

    /**
     * 获取全文索引
     *
     * @return java.lang.String
     * @Param [space]
     **/
    public static String showFullIndexes(String space) {
        return "USE " + space + ";SHOW FULLTEXT INDEXES;";
    }

    /**
     * 删除全文索引
     *
     * @return java.lang.String
     * @Param [graphDropAttribute, fullIndexName]
     **/
    public static String dropFullIndex(GraphDropAttribute graphDropAttribute, String fullIndexName) {
        String dropFullIndex = String.format("USE `%s`; DROP FULLTEXT INDEX %s;"
                , graphDropAttribute.getSpace(), fullIndexName);
        log.info("删除全文索引 -gql语句:{}", dropFullIndex);
        return dropFullIndex;
    }

    /**
     * 补充信息
     *
     * @return java.lang.String
     * @Param [tag, ids]
     **/
    public static String vertexAskQueryByTag(String tag, List<String> ids) {
        String vertexAskQueryByTag = String.format(" MATCH p=(v:`%s`)-[e]->(v2) WHERE id(v2) IN %s  RETURN nodes(p) LIMIT 1000"
                , tag, JSONUtil.toJsonStr(ids));
        log.info("补充信息 -gql语句:{}", vertexAskQueryByTag);
        return vertexAskQueryByTag;
    }

    /**
     * 共同邻居
     *
     * @return java.lang.String
     * @Param [space, ids]
     **/
    public static String commonNeighbor(String space, List<Object> ids) {

        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < ids.size(); i++) {
            if (i + 1 < ids.size()) {
                stringBuffer.append(" UNION GO FROM '" + ids.get(i) + "' OVER * REVERSELY YIELD src(edge) as id) INTERSECT(GO FROM '" + ids.get(i + 1) + "' OVER *  YIELD dst(edge) as id ");
            }
        }
        log.info(stringBuffer.toString());
        String commonNeighbor = String.format("USE `%s`; (GO FROM '%s' OVER *  YIELD dst(edge) as id  %s UNION GO FROM '%s' OVER * REVERSELY YIELD src(edge) as id)",
                space, ids.get(0), stringBuffer, ids.get(ids.size() - 1));
        log.info("共同邻居 -gql语句:{}", commonNeighbor);
        return commonNeighbor;
    }

    public static String findPathList(String space, List<String> row, List<Object> ids, String vidType) {
        String str = JSONUtil.toJsonStr(row);
        String idsStr = JSONUtil.toJsonStr(ids);
        String findPathList = String.format("USE `%s`; FIND ALL PATH WITH PROP FROM %s TO %s OVER * BIDIRECT UPTO 1 STEPS YIELD path as p | limit 1000;"
                , space, str.substring(1, str.length() - 1), idsStr.substring(1, idsStr.length() - 1));
        log.info("match查询 -gql语句:{}", findPathList);
        return findPathList;
    }

    /**
     * 根据一个点查询其关联的所有点信息
     * MATCH (v)-[:twin_entity_rela_twinCode_0830_1_twinRelationCode_1]->(n) WHERE id(v) == 'entityCode_0830_1' RETURN properties(n)
     * @param space
     * @param edge
     * @param vid
     * @return
     */
    public static String getRelatedVertexInfo(GraphRelationQuery request) {
        String space = request.getSpace();
        String edge = request.getEdge();
        String vid = request.getVid();
        String vertexTagsQuery = String.format("USE `%s`; MATCH (v)-[e:%s]->(n) WHERE id(v) == '%s' RETURN properties(n),properties(e)"
                , space, edge, vid);
        log.info("根据一个点查询其关联的所有点信息-gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * 从edge中查询tag和vid
     * @param request
     * @return
     */
    public static String getTagAndVidsFromEdge(String space, String edge) {
        String ngql = String.format("USE `%s`; MATCH (v)-[e:%s]->(n) WHERE id(v) == '%s' RETURN tags(v), properties(v)"
                , space, edge);
        log.info("从edge中查询tag和vid-gql语句:{}", ngql);
        return ngql;
    }

    /**
     * 执行原生ngql
     * @param request
     * @return
     */
    public static String executeNGQL(GraphRelationQuery request) {
        String space = request.getSpace();
        String ngql = request.getNgql();
        String vertexTagsQuery = String.format("USE `%s`; %s", space, ngql);
        log.info("执行gql语句:{}", vertexTagsQuery);
        return vertexTagsQuery;
    }

    /**
     * 判断是否是日期格式字符串
     * 时间类型要在Nebula中转成datetime("2022-01-10 14:20:00.00")格式
     * @param request
     * @return
     */
    public static boolean isDateFormat(String dateStr) {
        try {
            DateUtil.parse(dateStr);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

}
