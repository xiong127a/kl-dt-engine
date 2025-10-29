package com.zb.kl.service.graphdb;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.entity.dto.nebula.*;
import com.zb.kl.kldtppp.graphdb.GraphDBOperations;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.ThreadPoolUtil;
import com.zb.kl.nebulagraph.dto.*;
import com.zb.kl.nebulagraph.service.GraphCommonService;
import com.zb.kl.nebulagraph.service.SpaceService;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.AttributeVo;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.CommonVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.internal.util.typedef.internal.S;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.annotation.Resource;

import java.util.*;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Collectors;


/**
 * NebulaGraph图数据库操作类
 */
@Slf4j
@Service
public class NebulaGraphOperationService extends GraphDBOperations {
    @Value("${nebula.abilityCenterCode}")
    private String spaceName;

    @Resource
    SpaceService spaceService;
    @Resource
    GraphCommonService graphCommonService;
    @Resource
    DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Value("${nebula.abilityCenterName}")
    private String abilityCenterName;
    private final ThreadPoolExecutor poolExecutor = ThreadPoolUtil.createThreadPool("NebulaGraphOperationService");

    /**
     * 创建能力中心
     * @param request
     * @return
     */
    @Override
    public Response createAbilityCenter(AbilityCenterCreateDto request) {
        request.setAbilityCode(spaceName);
        request.setAbilityName(abilityCenterName);
        List<CommonVo> list = null;
        try {
            GraphCreateSpace graphCreateSpace = GraphCreateSpace.builder()
                    .space(request.getAbilityCode())
                    .spaceChineseName(request.getAbilityName())
                    .comment(request.getDescription())
                    .fixedType("FIXED_STRING")
                    .size("50")
                    .partitionNum(3)
                    .replicaFactor(3)
                    .build();
            list = spaceService.createSpace(graphCreateSpace);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            log.error("createAbilityCenter异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 删除能力中心
     * @param request
     * @return
     */
    @Override
    public Response deleteAbilityCenter(AbilityCenterCreateDto request) {
        request.setAbilityCode(spaceName);
        request.setAbilityName(abilityCenterName);
        List<CommonVo> list = null;
        try {
            GraphCreateSpace graphCreateSpace = GraphCreateSpace.builder()
                    .space(request.getAbilityCode())
                    .build();
            list = spaceService.dropSpace(graphCreateSpace);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            log.error("deleteAbilityCenter异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 创建或更新TAG表
     * @param request
     */
    public void createOrUpdateTagDefinition(TwinEntityCreateDto request) {
        //查询TAG表是否已经存在
        GraphShowInfo graphShowInfo = GraphShowInfo.builder()
                .space(request.getAbilityCode() == null ? spaceName : request.getAbilityCode())//能力中心code
                .attribute("tag")
                .attributeName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 【孪生体code】
                .build();
        //attributeVoList=[{"latencyInUs":1465,"spaceName":"kl_ability_center","data":[{"meta":[null,null,null,null,null],"ro w":["entityCode","string","NO","NULL","孪生体实体code"]},{"meta":[null,null,null,null,null],"row":["entityName","string","YES","NULL","孪生体实体名称"]},{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["PROP_taikongliliangshuxingxinxi·A ttr_fenbianlv","string","YES","NULL","分辨率"]},{"meta":[null,null,null,null,null],"row":["PROP_taikongliliangshuxingxinxi·Attr_fugaifanwei","string","YES","NULL","覆盖范围"]},{"meta":[null,null,null,null,null],"row":["PROP_taikongliliangshuxingxinxi·Attr_weixingshuliang","string","YES","NULL","卫星数量"]},{"meta":[null,null,null,null,null],"row":["PROP_taikongliliangshuxingxinxi·Attr_guidaoleixing","string","YES","NULL","轨道类型"]},{"meta":[null,null,null,null,null],"row":["code","string","YES","NULL","编码"]},{"meta":[null,null,null,null,null],"row":["name","string","YES","NULL","名称"]},{"meta":[null,null,null,null,null],"row":["descrip tion","string","YES","NULL","描述"]},{"meta":[null,null,null,null,null],"row":["parentName","string","YES","NULL","父孪生体code"]},{"meta":[null,null,null,null,null],"row":["lineage","string","YES","NULL","血缘链"]},{"meta":[null,null,null,null,null],"row":["organizationTree","string","YES","NULL","组织树"]},{"meta":[null,null,null,null,null],"row":["alias","string","YES","NULL","别名"]}],"columns":["Field","Type","Null","Default","Comment"],"errors":{"code":0}}]
        List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showAttributeInfo(graphShowInfo), AttributeVo.class);
        log.info("attributeVoList={}", JSON.toJSON(attributeVoList));
        //TAG已经存在,更新
        if (attributeVoList != null){
            AttributeVo attributeVo = attributeVoList.get(0);
            List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
            //TAG已有的列
            List<String> columns = new ArrayList<>();
            for (AttributeVo.DataBean dataBean : dataBeanList) {
                String columnName = dataBean.getRow().get(0);
                columns.add(columnName);
            }
            log.info("columns={}", columns);

            //要创建的列
            List<TwinEntityPropertyDto> propertys = request.getPropertyList();
            log.info("propertys移除前={}", request.getPropertyList());
            // 移除已存在的属性
            propertys.removeIf(property -> columns.contains(property.getPropertyCode()));
            if (CollUtil.isEmpty(propertys)){
                log.info("Nebula TAG:twin_entity_{}中没有要新增的字段,不处理", request.getTwinCode());
                return;
            }
            log.info("propertys移除后={}", request.getPropertyList());
            //将TAG缺少的字段补充上
            addTagColumns(request);

        }else{
            //TAG不存在,创建
            createTwinEntity(request);
        }

    }

    /**
     * 创建孪生体实体表
     * @param request
     * @return
     */
    @Override
    public Response createTwinEntity(TwinEntityCreateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            // 孪生体实体表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            //下面是默认字段
            propertyList.add(new PropertyBean("abilityCode", "string", "能力中心code", "NULL", ""));
            propertyList.add(new PropertyBean("entityId", "string", "孪生体实体id", "NULL", ""));
            propertyList.add(new PropertyBean("entityCode", "string", "孪生体实体code", "NOT NULL", ""));
            propertyList.add(new PropertyBean("entityName", "string", "孪生体实体名称", "NULL", ""));
            List<TwinEntityPropertyDto> propertys = request.getPropertyList();
            //实体属性，动态生成
            for (TwinEntityPropertyDto property : propertys) {
                propertyList.add(new PropertyBean(property.getPropertyCode(), property.getPropertyDataType(), property.getPropertyName(), "", property.getDefaultValue()));
            }

            GraphCreateTagEdge graphCreateTagEdge = GraphCreateTagEdge.builder()
                    .space(request.getAbilityCode() == null ? spaceName : request.getAbilityCode())//能力中心code
                    .tagEdgeName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 【孪生体code】
                    .tagEdgeComment("孪生体实体")
                    .propertyList(propertyList)//字段
                    .type("tag")
                    .color("")
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createTagEdge(graphCreateTagEdge), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 给TAG添加字段
     * @param request
     * @return
     */
    @Override
    public Response addTagColumns(TwinEntityCreateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            // 孪生体实体表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            List<TwinEntityPropertyDto> propertys = request.getPropertyList();
            //实体属性，动态生成
            for (TwinEntityPropertyDto property : propertys) {
                propertyList.add(new PropertyBean(property.getPropertyCode(), property.getPropertyDataType(), property.getPropertyName(), "", ""));
            }

            //propertyList.add(new PropertyBean("entityCode", "string", "孪生体实体code", "NOT NULL", "NULL"));

            GraphAddAttributes graphAddAttributes = GraphAddAttributes.builder()
                    .space(request.getAbilityCode() == null ? spaceName : request.getAbilityCode())//能力中心code
                    .attribute("tag")
                    .attributeName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 【孪生体code】
                    .propertyList(propertyList)//字段
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.addAttributeProperties(graphAddAttributes), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 孪生体实体数据保存入参
     * @param request
     * @return
     */
    @Override
    public Response insertTwinEntityData(TwinEntityDataInsertUpdateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            String vidType = graphCommonService.getVidType(request.getAbilityCode());
            List<TwinEntityPropertyDto> propertyList = request.getPropertyList();

            //字段名
            List<String> tagList = new ArrayList<>();
            //字段值
            List<Object> tagValueList = new ArrayList<>();
            tagList.add("abilityCode");
            tagValueList.add(request.getAbilityCode());
            tagList.add("entityId");
            tagValueList.add(request.getEntityId());
            tagList.add("entityCode");
            tagValueList.add(request.getEntityCode());
            tagList.add("entityName");
            tagValueList.add(request.getEntityName());

            for (TwinEntityPropertyDto property : propertyList) {
                tagList.add(property.getPropertyCode());
                tagValueList.add(property.getPropertyValue());
            }

            GraphCreateVertex graphCreateVertex = GraphCreateVertex.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 孪生体id
                    .pointKey(request.getEntityCode())//主键,entityCode
                    .tagList(tagList)//要插入的字段
                    .tagValueList(tagValueList)//要插入的字段的值,顺序要和字段一致
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createPoint(graphCreateVertex, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 更新TAG中VERTEX
     * @param request
     * @return
     */
    @Override
    public Response updateTwinEntityData(TwinEntityDataInsertUpdateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            String vidType = graphCommonService.getVidType(request.getAbilityCode());
            List<TwinEntityPropertyDto> propertyList = request.getPropertyList();

            //字段名
            List<String> tagList = new ArrayList<>();
            //字段值
            List<Object> tagValueList = new ArrayList<>();
            tagList.add("abilityCode");
            tagValueList.add(request.getAbilityCode());
            tagList.add("entityCode");
            tagValueList.add(request.getEntityCode());
            tagList.add("entityName");
            tagValueList.add(request.getEntityName());

            for (TwinEntityPropertyDto property : propertyList) {
                tagList.add(property.getPropertyCode());

                String propertyDataType = property.getPropertyDataType();
                if ("datetime".equalsIgnoreCase(propertyDataType)){
                    //日期类型特殊处理
                    String dateValue = "datetime('"+DateUtil.parse(property.getPropertyValue()).toString("yyyy-MM-dd HH:mm:ss.SSS")+"')";
                    tagValueList.add(dateValue);
                    log.info("updateTwinEntityData-dateValue={}", dateValue);
                }else{
                    tagValueList.add(property.getPropertyValue());
                }
            }

            GraphUpdateVertex graphUpdateVertex = GraphUpdateVertex.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 孪生体id
                    .pointKey(request.getEntityCode())//主键,entityCode
                    .tagList(tagList)//要更新的字段
                    .tagValueList(tagValueList)//要更新的字段的值,顺序要和字段一致
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.updateVertex(graphUpdateVertex, vidType), CommonVo.class);
            if (CollUtil.isEmpty(list)) {
                return Response.failure(-1, "更新Nebula实体失败！");
            }
        } catch (Exception e) {
            log.error("updateTwinEntityData error,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 删除TAG中VERTEX
     * @param request
     * @return
     */
    @Override
    public Response deleteTwinEntityData(TwinEntityDataInsertUpdateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            String vidType = graphCommonService.getVidType(request.getAbilityCode());
            List<TwinEntityPropertyDto> propertyList = request.getPropertyList();

            GraphDeleteVertex graphDeleteVertex = GraphDeleteVertex.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .vid(request.getEntityCode())//实体code
                    .build();
            //删除点时同时删除边关系,使用WITH EDGE
            list = graphCommonService.executeJson(NebulaUtil.deleteVertexEdge(graphDeleteVertex, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            log.error("deleteTwinEntityData异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 删除孪生体实体表
     * @param request
     * @return
     */
    @Override
    public Response dropTwinEntity(TwinEntityCreateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            GraphDropTag graphDropTag = GraphDropTag.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagName("twin_entity_" + request.getTwinCode())//表名：twimin_entity_ + 孪生体code
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.dropTag(graphDropTag), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 创建孪生体实体关系表
     * @param request
     * @return
     */
    @Override
    public Response createTwinEntityRela(TwinEntityRelaCreateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            // 孪生体实体关联表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            //关联属性
            List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();
            propertyList.add(new PropertyBean("abilityCode", "string", "能力中心code", "NULL", "NULL"));
            propertyList.add(new PropertyBean("twinCode", "string", "孪生体code", "NULL", "NULL"));
            propertyList.add(new PropertyBean("relaTwinCode", "string", "关联的孪生体code", "NULL", "NULL"));
            for (TwinEntityRelaPropDto twinEntityRelaPropDto : relaPropList) {
                propertyList.add(new PropertyBean(twinEntityRelaPropDto.getEntityRelaPropCode(), "string", twinEntityRelaPropDto.getEntityRelaPropName(), "NULL", "NULL"));
            }

            GraphCreateTagEdge graphCreateTagEdge = GraphCreateTagEdge.builder()
                    .space(request.getAbilityCode() == null ? spaceName : request.getAbilityCode())//能力中心code
                    .tagEdgeName("twin_entity_rela_" + request.getTwinCode() + "_" + request.getTwinRelationCode())//表名：twin_entity_rela_【孪生体关联code】
                    .tagEdgeComment("孪生体实体关系")
                    .propertyList(propertyList)//字段
                    .type("edge")
                    .color("")
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createTagEdge(graphCreateTagEdge), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 【知识图谱】-创建EDGE表
     * @param request
     * @return
     */
    @Override
    public Response createKnowledgeGraphEdge(KnowledgeGraphEdgeCreateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            // 孪生体实体关联表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            //默认关联属性
            List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();
            //癣relaPropList中的entityRelaPropCode组装成List<String>
            List<String> relaPropCodeList = relaPropList.stream().map(TwinEntityRelaPropDto::getEntityRelaPropCode).collect(Collectors.toList());
            if (!relaPropCodeList.contains("abilityCode")){
                propertyList.add(new PropertyBean("abilityCode", "string", "能力中心code", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("relationCode")){
                propertyList.add(new PropertyBean("relationCode", "string", "关联code", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("relationName")){
                propertyList.add(new PropertyBean("relationName", "string", "关联名称", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("linkType")){
                propertyList.add(new PropertyBean("linkType", "string", "关联类型", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("REF_guanxileixing")){
                propertyList.add(new PropertyBean("REF_guanxileixing", "string", "关系类型", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("REF_xianxingyinxing")){
                propertyList.add(new PropertyBean("REF_xianxingyinxing", "string", "显性隐性", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("REF_kaishishijian")){
                propertyList.add(new PropertyBean("REF_kaishishijian", "string", "开始时间", "NULL", "NULL"));
            }
            if (!relaPropCodeList.contains("REF_jieshushijian")){
                propertyList.add(new PropertyBean("REF_jieshushijian", "string", "结束时间", "NULL", "NULL"));
            }

            //附加关联属性,从本体配置中取
            for (TwinEntityRelaPropDto twinEntityRelaPropDto : relaPropList) {
                propertyList.add(new PropertyBean(twinEntityRelaPropDto.getEntityRelaPropCode(), "string", twinEntityRelaPropDto.getEntityRelaPropName(), "NULL", "NULL"));
            }

            GraphCreateTagEdge graphCreateTagEdge = GraphCreateTagEdge.builder()
                    //.space(request.getAbilityCode() == null ? abilityCenterCode : request.getAbilityCode())//能力中心code
                    .space(spaceName)
                    .tagEdgeName("knowledge_" + request.getOrganizationEntityCode())//表名：knowledge_【组织实体code】
                    .tagEdgeComment("孪生体实体关系")
                    .propertyList(propertyList)//字段
                    .type("edge")
                    .color("")
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createTagEdge(graphCreateTagEdge), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure(-1, "创建EDGE表失败");
            }

            Future<?> future = poolExecutor.submit(() -> {
                try {
                    /**
                     * 刚创建完EDGE后不可用,meta 服务先把 schema 写入，再由各 storaged 在下一个心跳周期（默认 10 s）内拉到本地缓存。只有等拉取完成，
                     * storage 才承认这条 edge type 存在，否则就会报edge not found、Storage Error: Vertex or edge not found 等错
                     */
                    String edgeName = "knowledge_" + request.getOrganizationEntityCode();
                    log.info("等待EDGE表：{}可用,11s...", edgeName);
                    Thread.sleep(11000);
                    log.info("EDGE:{}已可用", edgeName);

                    List<String> propertyNameList2 = Arrays.asList("relationName");
                    createIndex("edge", "knowledge_" + request.getOrganizationEntityCode(), propertyNameList2);

                } catch (Exception e) {
                    log.error("createKnowledgeGraphEdge异常：{}", e);
                }
            });
        } catch (Exception e) {
            log.error("createKnowledgeGraphEdge异常：{}", e);
            return Response.failure(e);
        }
        return Response.success(list);
    }

    /**
     * 查询EDGE数据量
     *
     * @param graphCode@return
     */
    @Override
    public int getEdgeCount(String edgeName, String whereCondition) {
        return graphCommonService.getEdgeCount(NebulaUtil.getEdgeCountNgql(spaceName, edgeName, whereCondition));
    }

    /**
     * 【知识图谱】-创建索引
     * @param type tag/edge
     * @param tagOrEdgeName
     * @param propertyNameList
     * @return
     */
    public void createIndex(String type, String tagOrEdgeName, List<String> propertyNameList) {
        String indexName = "";
        try {
            //要添加索引的字段,多个值时是复合索引
            List<AttributeBean> attributeBeanList = new ArrayList<>();
            for (String propertyName : propertyNameList) {
                //索引长度:属性为string 必须有长度,其他类型不可传入,全部指定为50
                attributeBeanList.add(AttributeBean.builder().propertyName(propertyName).indexLength("50").build());
            }
            //索引名称：idx_knowledge_【组织实体code】_【字段】
            indexName = "idx_" + tagOrEdgeName + "_" + String.join("_", propertyNameList);
            GraphCreateIndex graphCreateIndex = GraphCreateIndex.builder()
                    .space(spaceName)
                    .type(type)
                    .indexName(indexName)
                    .tagEdgeName(tagOrEdgeName)
                    .attributeBeanList(attributeBeanList)
                    .build();
            //将入参打印出来
            log.info("createIndex,索引名:{},入参：{}", indexName, graphCreateIndex);
            List list = graphCommonService.executeJson(NebulaUtil.createIndex(graphCreateIndex), CommonVo.class);

            //创建完索引后再等待5s等索引生效
            Thread.sleep(5000);
        } catch (Exception e) {
            log.error("createIndex：{indexName}异常,e={}", indexName, e);
        }
    }

    /**
     * 【知识图谱】-查询EDGE表的字段,包含定义
     * @param request
     * @return
     */
    @Override
    public Response getKnowledgeGraphEdgeColumns(KnowledgeGraphEdgeCreateDto request) {
        request.setAbilityCode(spaceName);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            GraphShowInfo graphShowInfo = GraphShowInfo.builder()
                    .space(spaceName)
                    .attribute("edge")
                    .attributeName("knowledge_" + request.getOrganizationEntityCode())//表名：knowledge_【组织实体code】
                    .build();
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showAttributeInfo(graphShowInfo), AttributeVo.class);
            if (CollUtil.isEmpty(attributeVoList)) {
                return Response.failure(-1, "没有符合要求的数据");
            }
            return Response.success(attributeVoList);
            /*for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    Map<String, Object> map = convertRowToMap(row);
                    result.add(map);
                }
            }*/
        }catch (Exception e){
            log.error("showKnowledgeGraphEdgeColumns异常：{}", e.getMessage());
            return Response.failure(e.getMessage());
        }
    }

    /**
     * 【知识图谱】-查询EDGE表的字段编码code
     * @param request
     * @return
     */
    @Override
    public List<String> getKnowledgeGraphEdgeColumnCodes(KnowledgeGraphEdgeCreateDto request) {
        request.setAbilityCode(spaceName);
        try {
            GraphShowInfo graphShowInfo = GraphShowInfo.builder()
                    .space(spaceName)
                    .attribute("edge")
                    .attributeName("knowledge_" + request.getOrganizationEntityCode())//表名：knowledge_【组织实体code】
                    .build();
            //attributeVoList=[{"spaceName":"kl_ability_center","latencyInUs":1565,"errors":{"code":0},"data":[{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["relationCode","string","YES","NULL","关联code"]},{"meta":[null,null,null,null,null],"row":["relationName","string","YES","NULL","关联名称"]},{"meta":[null,null,null,null,null],"row":["linkType","string","YES","NULL","关联类型"]},{"meta":[null,null,null,null,null],"row":["REF_guanxileixing","string","YES","NULL","关系类型"]},{"meta":[null,null,null,null,null],"row":["REF_xianxingyinxing","string","YES","NULL","显性隐性"]},{"meta":[null,null,null,null,null],"row":["REF_kaishishijian","string","YES","NULL","开始时间"]},{"meta":[null,null,null,null,null],"row":["REF_jieshushijian","string","YES","NULL","结束时间"]}],"columns":["Field","Type","Null","Default","Comment"]}]
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showAttributeInfo(graphShowInfo), AttributeVo.class);
            if (CollUtil.isEmpty(attributeVoList)) {
                return null;
            }

            List<String> result = new ArrayList<>();
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    if (CollUtil.isNotEmpty(row)) {
                        result.add(row.get(0));
                    }
                }
            }
            return result;
        }catch (Exception e){
            log.error("showKnowledgeGraphEdgeColumns异常：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 【知识图谱】-查询TAG表字段
     * @param request
     * @return
     */
    @Override
    public List<String> getTagColumns(String spaceName, String tagName) {
        try {
            GraphShowInfo graphShowInfo = GraphShowInfo.builder()
                    .space(spaceName)
                    .attribute("tag")
                    .attributeName(tagName)
                    .build();
            //attributeVoList=[{"spaceName":"kl_ability_center","latencyInUs":1565,"errors":{"code":0},"data":[{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["relationCode","string","YES","NULL","关联code"]},{"meta":[null,null,null,null,null],"row":["relationName","string","YES","NULL","关联名称"]},{"meta":[null,null,null,null,null],"row":["linkType","string","YES","NULL","关联类型"]},{"meta":[null,null,null,null,null],"row":["REF_guanxileixing","string","YES","NULL","关系类型"]},{"meta":[null,null,null,null,null],"row":["REF_xianxingyinxing","string","YES","NULL","显性隐性"]},{"meta":[null,null,null,null,null],"row":["REF_kaishishijian","string","YES","NULL","开始时间"]},{"meta":[null,null,null,null,null],"row":["REF_jieshushijian","string","YES","NULL","结束时间"]}],"columns":["Field","Type","Null","Default","Comment"]}]
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showAttributeInfo(graphShowInfo), AttributeVo.class);
            if (CollUtil.isEmpty(attributeVoList)) {
                return null;
            }

            List<String> result = new ArrayList<>();
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    if (CollUtil.isNotEmpty(row)) {
                        result.add(row.get(0));
                    }
                }
            }
            return result;
        }catch (Exception e){
            log.error("showKnowledgeGraphEdgeColumns异常：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 【知识图谱】-给EDGE TYPE添加字段
     * @param request
     * @return
     */
    @Override
    public Response addKnowledgeGraphEdgeColumns(KnowledgeGraphEdgeColumnsDto request) {
        List list = null;
        try {
            log.info("addKnowledgeGraphEdgeColumns入参：{}", JSON.toJSONString(request));
            // 孪生体实体表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            List<KGNebulaEdgeSchemaDto> propertys = request.getKgNebulaEdgeSchemaList();
            //实体属性，动态生成
            for (KGNebulaEdgeSchemaDto property : propertys) {
                String allowNull = StrUtil.isNotEmpty(property.getAllowNull()) ? property.getAllowNull() : "NULL";
                String defaultValue = StrUtil.isNotEmpty(property.getDefaultValue()) ? property.getDefaultValue() : "NULL";
                propertyList.add(new PropertyBean(property.getPropertyCode(), "string", property.getPropertyName(), property.getAllowNull(), property.getDefaultValue()));
                //propertyList.add(new PropertyBean("entityCode", "string", "孪生体实体code", "NOT NULL", "NULL"));
            }

            GraphAddAttributes graphAddAttributes = GraphAddAttributes.builder()
                    .space(spaceName)//能力中心code
                    .attribute("edge")
                    .attributeName("knowledge_" + request.getGraphEntityCode())//表名：knowledge_【实体code】
                    .propertyList(propertyList)//字段
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.addAttributeProperties(graphAddAttributes), CommonVo.class);
            if (CollUtil.isEmpty(list)) {
                return Response.failure(-1, "添加字段失败");
            }
        } catch (Exception e) {
            log.error("addKnowledgeGraphEdgeColumns异常：{}", e);
            return Response.failure(-1, "添加字段异常："+e);
        }
        return Response.success(list);
    }

    /**
     * 【知识图谱】-给EDGE TYPE删除字段
     * @param request
     * @return
     */
    @Override
    public Response deleteKnowledgeGraphEdgeColumns(KnowledgeGraphEdgeColumnsDto request) {
        List list = null;
        try {
            // 孪生体实体表字段
            List<String> propertyNameList = new ArrayList<>();
            List<KGNebulaEdgeSchemaDto> propertys = request.getKgNebulaEdgeSchemaList();
            //实体属性，动态生成
            for (KGNebulaEdgeSchemaDto property : propertys) {
                propertyNameList.add(property.getPropertyCode());
            }

            GraphDelAttribute graphDelAttributes = GraphDelAttribute.builder()
                    .space(spaceName)//能力中心code
                    .attribute("edge")
                    .attributeName("knowledge_" + request.getGraphEntityCode())//表名：knowledge_【实体code】
                    .propertyNameList(propertyNameList)//字段
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.delAttributeProperty(graphDelAttributes), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 【知识图谱】-删除EDGE
     *
     * @param request
     * @return
     */
    @Override
    public Response dropKnowledgeGraphEdge(KnowledgeGraphEdgeDropDto request) {
        try {
            //表名：knowledge_【组织实体code】
            String edgeName = "knowledge_" + request.getOrganizationEntityCode();

            /**
             * 1.删除索引，删除之前先查一下索引，得先删索引才能删表
             * 由于Nebula没有能指定表删除索引的方法,只能查询所有索引匹配表删除
             */
            GraphShowIndex graphShowInfo = GraphShowIndex.builder()
                    .space(spaceName)//能力中心code
                    .attribute("edge")
                    .build();
            List<AttributeVo> indexList = graphCommonService.executeJson(NebulaUtil.showIndexes(graphShowInfo), AttributeVo.class);
            for (AttributeVo attributeVo : indexList) {
                List<AttributeVo.DataBean> deleteDataList = attributeVo.getData();
                if (CollUtil.isNotEmpty(deleteDataList)) {
                    for (AttributeVo.DataBean dataBean : deleteDataList) {
                        List<String> rowList = dataBean.getRow();
                        if (CollUtil.isNotEmpty(rowList)) {
                            /**
                             * row里第一个是索引名称，第二个是EDGE名，第三个是索引字段
                             * {"code":0,"data":[{"latencyInUs":1489,"spaceName":"kl_ability_center","data":[{"meta":[null,null,"[]"],"row":["i_knowledge_entity_294c37bf07e547d29b6818b8df1ff020_relationname","knowledge_ENTITY_294c37bf07e547d29b6818b8df1ff020","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_2976159ba23840329d0ede2fa38f1558_relationname","knowledge_ENTITY_2976159ba23840329d0ede2fa38f1558","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_2af7a2d1cf2e4fcaaab004855339c081_relationname","knowledge_ENTITY_2af7a2d1cf2e4fcaaab004855339c081","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_4f897e9ee2ec4177968029635a652eae_relationname","knowledge_ENTITY_4f897e9ee2ec4177968029635a652eae","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_5b8fb3fbda7d4385ab0a41ee150c678a_relationname","knowledge_ENTITY_5b8fb3fbda7d4385ab0a41ee150c678a","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_68f6209a65384f5bb0dd1717a1ff2863_relationname","knowledge_ENTITY_68f6209a65384f5bb0dd1717a1ff2863","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_7102a89e6c4c4662a7919550aeffad86_relationname","knowledge_ENTITY_7102a89e6c4c4662a7919550aeffad86","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_da277510214f460cb33213e3a7ffd210_relationname","knowledge_ENTITY_da277510214f460cb33213e3a7ffd210","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_knowledgegraph_relationcode","knowledge_ENTITY_KnowledgeGraph","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_knowledgegraph_relationname","knowledge_ENTITY_KnowledgeGraph","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["i_knowledge_entity_knowledgegraph_twin_relationname","knowledge_ENTITY_KnowledgeGraph_twin","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_069a11583823415481dfbe306d37a640_relationName","knowledge_ENTITY_069a11583823415481dfbe306d37a640","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_48b1267a356f4fea8c1f7f4b6e5a43fd_relationName","knowledge_ENTITY_48b1267a356f4fea8c1f7f4b6e5a43fd","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_4b84dfdd38204998b8dac774fc8116c7_relationCode","knowledge_ENTITY_4b84dfdd38204998b8dac774fc8116c7","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_4b84dfdd38204998b8dac774fc8116c7_relationName","knowledge_ENTITY_4b84dfdd38204998b8dac774fc8116c7","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_5123347f49f64fb183dfb29283fa2e16_relationName","knowledge_ENTITY_5123347f49f64fb183dfb29283fa2e16","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_53e8a3412899431cbceed843643c63c7_relationName","knowledge_ENTITY_53e8a3412899431cbceed843643c63c7","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_7b30bebb0f5f45c0b51b1ae9abd574b6_relationName","knowledge_ENTITY_7b30bebb0f5f45c0b51b1ae9abd574b6","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_891cd8fa434b489db55bbd230b4db62a_relationName","knowledge_ENTITY_891cd8fa434b489db55bbd230b4db62a","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_c6a198bb50f24f72b84e66ea00943d6d_relationName","knowledge_ENTITY_c6a198bb50f24f72b84e66ea00943d6d","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_ef42061d94ed419397a0918796d188c6_relationName","knowledge_ENTITY_ef42061d94ed419397a0918796d188c6","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt2_yjh_relationCode","knowledge_ENTITY_testzt2_yjh","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt2_yjh_relationName","knowledge_ENTITY_testzt2_yjh","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt3_yjh_relationCode","knowledge_ENTITY_testzt3_yjh","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt3_yjh_relationName","knowledge_ENTITY_testzt3_yjh","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt4_yjh_relationName","knowledge_ENTITY_testzt4_yjh","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt_relationCode","knowledge_ENTITY_testzt","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_testzt_relationName","knowledge_ENTITY_testzt","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_uuuuu_relationName","knowledge_ENTITY_uuuuu","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh09281348_relationName","knowledge_ENTITY_yjh09281348","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh09281400_relationName","knowledge_ENTITY_yjh09281400","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh_10141041_relationCode","knowledge_ENTITY_yjh_10141041","[\"relationCode\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh_10141041_relationName","knowledge_ENTITY_yjh_10141041","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh_10151749_relationName","knowledge_ENTITY_yjh_10151749","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh_10171746_relationName","knowledge_ENTITY_yjh_10171746","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_knowledge_ENTITY_yjh_10171822_relationName","knowledge_ENTITY_yjh_10171822","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["idx_relationName","knowledge_ENTITY_yjh09281330","[\"relationName\"]"]},{"meta":[null,null,"[]"],"row":["index","twin_entity_rela_DT_test1_REF_entity_belong_org","[]"]}],"totalNum":0,"columns":["Index Name","By Edge","Columns"],"errors":{"code":0}}],"message":"请求成功！"}
                             */
                            String rowIndexName = rowList.get(0);
                            String rowEdgeName = rowList.get(1);
                            //是当前EDGE表的话删除索引
                            if (edgeName.equalsIgnoreCase(rowEdgeName)){
                                //删除索引
                                GraphDropAttribute graphDropIndex = GraphDropAttribute.builder()
                                        .space(spaceName)//能力中心code
                                        .attributeName(rowIndexName)//索引名
                                        .attribute("edge")//索引类型
                                        .build();
                                graphCommonService.executeJson(NebulaUtil.dropIndex(graphDropIndex), CommonVo.class);
                            }
                        }
                    }
                }
            }

            GraphDropEdge graphDropEdge = GraphDropEdge.builder()
                    .space(spaceName)//能力中心code
                    .edgeName(edgeName)
                    .build();
            List list = graphCommonService.executeJson(NebulaUtil.dropEdge(graphDropEdge), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            log.error("dropKnowledgeGraphEdge异常：{}", e);
        }
        return Response.success();
    }

    /**
     * 插入孪生体实体关系数据
     * @param request
     * @return
     */
    @Override
    public Response insertTwinEntityRelaData(@RequestBody TwinEntityRelaDataInsertDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            List<String> edgeList = new ArrayList<>();
            List<Object> edgeValueList = new ArrayList<>();

            //关联属性
            List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();
            edgeList.add("abilityCode");
            edgeValueList.add(request.getAbilityCode());
            edgeList.add("twinCode");
            edgeValueList.add(request.getTwinCode());
            edgeList.add("relaTwinCode");
            edgeValueList.add(request.getRelaTwinCode());
            for (TwinEntityRelaPropDto twinEntityRelaPropDto : relaPropList) {
                edgeList.add(twinEntityRelaPropDto.getEntityRelaPropCode());
                edgeValueList.add(twinEntityRelaPropDto.getEntityRelaPropValue());
            }

            GraphInsertEdge graphInsertEdge = GraphInsertEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinCode() + "_" + request.getTwinRelationCode())//表名：twin_entity_rela_【】_【关联code】
                    .srcVid(request.getEntityCode())//被关联的实体code
                    .dstVid(request.getRelaEntityCode())//要关联的实体code
                    .edgeList(edgeList)
                    .edgeValueList(edgeValueList)
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.insertEdge(graphInsertEdge, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 插入孪生体实体关系数据
     * @param request
     * @return
     */
    @Override
    public Response insertKnowledgeGraphEdgeData(@RequestBody KnowledgeGraphEdgeDataInsertDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            List<String> edgeList = new ArrayList<>();
            List<Object> edgeValueList = new ArrayList<>();

            //关联属性
            List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();
            if (!edgeList.contains("abilityCode")){
                edgeList.add("abilityCode");
                edgeValueList.add(request.getAbilityCode());
            }
            for (TwinEntityRelaPropDto twinEntityRelaPropDto : relaPropList) {
                edgeList.add(twinEntityRelaPropDto.getEntityRelaPropCode());
                edgeValueList.add(twinEntityRelaPropDto.getEntityRelaPropValue());
            }

            GraphInsertEdge graphInsertEdge = GraphInsertEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("knowledge_" + request.getGraphEntityCode())//表名：knowledge_【组织实体code】
                    .srcVid(request.getEntityCode())//源实体code
                    .dstVid(request.getRelaEntityCode())//关联实体code
                    .edgeList(edgeList)
                    .edgeValueList(edgeValueList)
                    .rank(request.getRank())
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            Response response = graphCommonService.executeJsonWithResponse(NebulaUtil.insertEdge(graphInsertEdge, vidType), CommonVo.class);
            if (response.getCode() != response.COMMON_SUCCESS){
                return Response.failure(-1, "保存实体关系失败:" + response.getMessage());
            }
        } catch (Exception e) {
            log.error("insertKnowledgeGraphEdgeData异常：{}", e);
            return Response.failure(-1, "保存实体关系异常:" + e);
        }
        return Response.success(list);
    }

    /**
     * 查询知识图谱关系数据
     *
     * @param request 图谱code
     * @return
     */
    @Override
    public Response getKnowledgeGraphEdgeData(KnowledgeGraphEdgeDataQueryDto request) {
        //查询条件
        String queryContent = request.getQueryContent();
        String edgeName = "knowledge_" + request.getGraphEntityCode();
        //String ngql = "USE "+spaceName+"; MATCH (a)-[e:" + edgeName + "]-(b) WHERE 1==1";

        List<Map<String, Object>> result = new ArrayList<>();
        List<AttributeVo> attributeVoList;
        String whereCondition = "";
        try {
            //符合条件的实体
            List<DigitalTwinEntity> entityList = null;
            //有搜索条件时
            if (StrUtil.isNotEmpty(queryContent)) {
                //通过实体名模糊查实体
                entityList = digitalTwinEntityMapper.getEntityListByTimeAndEntityNameFuzzy(null, null, queryContent);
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

                    whereCondition += " AND ( id(a) IN " + entityCodesStr +
                            " OR id(b) IN " + entityCodesStr;
                    if (StrUtil.isNotEmpty(queryContent)) {
                        whereCondition += " OR e.relationName =~ \".*" + queryContent + ".*\" ";
                    }
                    whereCondition += " ) ";
                }else{
                    //实体为空时只查关系
                    whereCondition += " AND e.relationName =~ \".*" + queryContent + ".*\" ";
                }
            }

            String ngql = "USE "+spaceName+"; ";
            if (StrUtil.isNotEmpty(whereCondition)){
                ngql += "MATCH (a)-[e:" + edgeName + "]-(b) WHERE 1==1 " + whereCondition;
            }else{
                ngql += "MATCH (a)-[e:" + edgeName + "]->(b) WHERE 1==1";
            }
            ngql += "  RETURN  " +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(a) ELSE properties(b) END  AS startTag," +
                    "  CASE WHEN src(e) == id(a) " +
                    "       THEN properties(b) ELSE properties(a) END  AS endTag," +
                    "  e ";

            if (request.getPageNum() != null && request.getPageSize() !=  null){
                int skip = (request.getPageNum() - 1) * request.getPageSize();
                String pageNgql = " SKIP " + skip + " LIMIT " + request.getPageSize() + " ;";
                ngql += pageNgql;
            }
            //attributeVoList = graphCommonService.executeJson(NebulaUtil.getEdgePage(graphPageEdge), AttributeVo.class);
            Response<AttributeVo> response = graphCommonService.executeJsonWithResponse(ngql, AttributeVo.class);
            if (response.COMMON_SUCCESS != response.getCode()) {
                return response;
            }

            attributeVoList = (List<AttributeVo>) response.getData();

            //查询总条数
            int edgeCount = graphCommonService.getEdgeCount(NebulaUtil.getEdgeCountNgql(spaceName, edgeName, whereCondition));
            attributeVoList.get(0).setTotalNum(edgeCount);

        } catch (Exception e) {
            log.error("executeNGQL,异常={}", e);
            return Response.failure(-1, e.getMessage());
        }
        return Response.success(attributeVoList);
    }

    /**
     * 执行nGQL语句
     * @param request
     * @return
     */
    @Override
    public Response<List<AttributeVo>> executeNGQL(NGQLQueryDto request) {
        log.info("executeNGQL,入参={}", request);
        List<Map<String, Object>> result = new ArrayList<>();
        List<AttributeVo> attributeVoList;
        try {
            //空间名没传时使用配置文件中的
            GraphRelationQuery graphRelationQuery = GraphRelationQuery.builder()
                    .space(StrUtil.isEmpty(request.getSpaceName()) ? spaceName : request.getSpaceName())
                    .ngql(request.getNGQL())
                    .build();
            Response response = graphCommonService.executeJsonWithResponse(NebulaUtil.executeNGQL(graphRelationQuery), AttributeVo.class);
            if (response.getCode() != response.COMMON_SUCCESS){
                log.error("executeNGQL失败,nGQL={}", response.getMessage());
                return Response.failure(-1, "执行nGQL失败:" + response.getMessage());
            }
            attributeVoList = (List<AttributeVo>) response.getData();
            return Response.success(attributeVoList);
        } catch (Exception e) {
            log.error("executeNGQL,异常={}", e);
            return Response.failure(-1, e.getMessage());
        }
    }

    /**
     * 更新孪生体实体关系数据
     * @param request
     * @return
     */
    public Response updateTwinEntityRelaData(@RequestBody TwinEntityRelaDataUpdateDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            List<String> edgeList = new ArrayList<>();
            List<Object> edgeValueList = new ArrayList<>();
            //关联属性
            List<TwinEntityRelaPropDto> relaPropList = request.getRelaPropList();
            for (TwinEntityRelaPropDto twinEntityRelaPropDto : relaPropList) {
                edgeList.add(twinEntityRelaPropDto.getEntityRelaPropCode());
                edgeValueList.add(new PropertyBean(twinEntityRelaPropDto.getEntityRelaPropCode(), "string", twinEntityRelaPropDto.getEntityRelaPropValue(), "NULL", "NULL"));
            }

            GraphUpdateEdge graphUpdateEdge = GraphUpdateEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinCode() + "_" + request.getTwinRelationCode())//表名：twin_entity_rela_【孪生体code】_【孪生体关联code】
                    .srcVid(request.getEntityCode())
                    .dstVid(request.getRelaEntityCode())
                    .edgeList(edgeList)
                    .edgeValueList(edgeValueList)
                    .build();
            String vidType = graphCommonService.getVidType(graphUpdateEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.updateEdge(graphUpdateEdge, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 删除孪生体实体关系数据
     * @param request
     * @return
     */
    @Override
    public Response deleteTwinEntityRelaData(@RequestBody TwinEntityRelaDataDeleteDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            GraphDeleteEdge graphInsertEdge = GraphDeleteEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinCode() + "_" + request.getTwinRelationCode())//表名：twin_entity_rela_【孪生体code】_【孪生体关联code】
                    .srcVid(request.getEntityCode())
                    .dstVid(request.getRelaEntityCode())
                    .rank(request.getRank())
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.deleteEdge(graphInsertEdge, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 删除实体出点和入点双向关系
     *
     * @param request
     * @return
     */
    @Override
    public Response deleteTwinEntityRelaDataInAndOut(String entityCode) {
        try {
            log.info("deleteTwinEntityRelaDataInAndOut-删除一个点的出入关系");
            /**
             * 生成删除关系的nGQL,出入点关系用UNION ALL一块查
             * GO FROM "ENTITY_yjh_09201637" OVER *
             * YIELD concat(
             *   "DELETE EDGE ", type(edge), " ",
             *   '"', src(edge), '"->"', dst(edge), '"@', rank(edge), ';'
             * ) AS stmt
             * UNION ALL
             * GO FROM "ENTITY_yjh_09201637" OVER * REVERSELY
             * YIELD concat(
             *   "DELETE EDGE ", type(edge), " ",
             *   '"', src(edge), '"->"', dst(edge), '"@', rank(edge), ';'
             * ) AS stmt
             */
            String ngql = " GO FROM \"" + entityCode + "\" OVER *\n" +
                    "YIELD concat(\n" +
                    "  \"DELETE EDGE \", type(edge), \" \",\n" +
                    "  '\"', src(edge), '\"->\"', dst(edge), '\"@', rank(edge), ';'\n" +
                    ") AS stmt " +
                    " UNION ALL " +
                    " GO FROM \"" + entityCode + "\" OVER * REVERSELY\n" +
                    " YIELD concat(\n" +
                    "  \"DELETE EDGE \", type(edge), \" \",\n" +
                    "  '\"', src(edge), '\"->\"', dst(edge), '\"@', rank(edge), ';'\n" +
                    ") AS stmt ";

            log.info("deleteTwinEntityRelaDataInAndOut-生成删除关系的nGQL={}", ngql);
            NGQLQueryDto request = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":0,"msg":"请求成功！","data":[{"latencyInUs":5139,"spaceName":"kl_ability_center","data":[{"meta":[null],"row":["DELETE EDGE knowledge_ENTITY_KnowledgeGraph \"ENTITY_d23524d352fa350eb6e63989cbfcdd7a\"->\"ENTITY_089343bf416338fda4777300914cfcd4\"@0;"]}],"columns":["stmt"],"errors":{"code":0}}]}
            Response response = this.executeNGQL(request);
            if (Response.success().getCode() == response.getCode()){
                // 处理返回的row数据,response.getData()=[{"latencyInUs":11791,"spaceName":"kl_ability_center","data":[],"columns":["insertNgql"],"errors":{"code":0}}]
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                for (AttributeVo attributeVo : dataList) {
                    List<AttributeVo.DataBean> deleteDataList = attributeVo.getData();
                    if (CollUtil.isNotEmpty(deleteDataList)) {
                        for (AttributeVo.DataBean dataBean : deleteDataList) {
                            List<String> rowList = dataBean.getRow();
                            if (CollUtil.isNotEmpty(rowList)) {
                                //删除语句,如：DELETE EDGE knowledge_ENTITY_KnowledgeGraph \"ENTITY_d23524d352fa350eb6e63989cbfcdd7a\"->\"ENTITY_089343bf416338fda4777300914cfcd4\"@0;
                                String deleteNgql = rowList.get(0);
                                log.info("deleteTwinEntityRelaDataInAndOut-执行删除关系nGQL={}", deleteNgql);
                                //执行ngql
                                NGQLQueryDto deleteEdgeData = NGQLQueryDto.builder()
                                        .nGQL(deleteNgql)
                                        .build();
                                this.executeNGQL(deleteEdgeData);
                            }
                        }
                    }
                }
            }else{
                return Response.failure(-1, "生成删除关系的nGQL失败：" + response.getData());
            }
        } catch (Exception e) {
            log.error("deleteTwinEntityRelaDataInAndOut-异常：{}", e);
            return Response.failure(-1, "删除孪生体实体关系数据异常：" + e);
        }
        return Response.success();
    }

    /**
     * 删除孪生体实体关系数据
     * @param request
     * @return
     */
    @Override
    public Response deleteKnowledgeGraphEdgeData(@RequestBody KnowledgeGraphEdgeDataDeleteDto request) {
        request.setAbilityCode(spaceName);
        List list = null;
        try {
            GraphDeleteEdge graphInsertEdge = GraphDeleteEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("knowledge_" + request.getGraphEntityCode())//表名：knowledge_【组织实体code】
                    .srcVid(request.getEntityCode())
                    .dstVid(request.getRelaEntityCode())
                    .rank(request.getRank())
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.deleteEdge(graphInsertEdge, vidType), CommonVo.class);
            if (list.isEmpty()) {
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 根据一个实体code查询其直接相关联的实体信息
     * @param request
     * @return
     */
    public Response getRelaEntityInfo(TwinEntityRelaDataQueryDto request) {
        request.setAbilityCode(spaceName);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            GraphRelationQuery graphRelationQuery = GraphRelationQuery.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edge("twin_entity_rela_" + request.getTwinCode() + "_" + request.getTwinRelationCode())//表名：twin_entity_rela_【孪生体code】_【孪生体关联code】
                    .vid(request.getEntityCode())
                    .build();
            //list = graphCommonService.executeJson(NebulaUtil.getRelatedVertexInfo(graphRelationQuery), CommonVo.class);
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.getRelatedVertexInfo(graphRelationQuery), AttributeVo.class);
            if (attributeVoList.isEmpty()) {
                return Response.failure();
            }
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    Map<String, Object> map = convertRowToMap(row);
                    result.add(map);
                }
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(result);
    }

    /**
     * 根据一个实体code、多个孪生体关联code查询其所有关联的实体
     * @param request
     * @return
     */
    @Override
    public Response getRelaEntitys(TwinEntityRelaDataQueryDto request) {
        request.setAbilityCode(spaceName);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<String> twinRelationCodeList = request.getTwinRelationCodeList();
            for (String twinRelationCode : twinRelationCodeList) {
                GraphRelationQuery graphRelationQuery = GraphRelationQuery.builder()
                        .space(request.getAbilityCode())//能力中心code
                        .edge("twin_entity_rela_" + request.getTwinCode() + "_" + twinRelationCode)//表名：twin_entity_rela_【孪生体code】_【孪生体关联code】
                        .vid(request.getEntityCode())
                        .build();
                List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.getRelatedVertexInfo(graphRelationQuery), AttributeVo.class);
                if (attributeVoList.isEmpty()) {
                    return Response.failure();
                }
                for (AttributeVo attributeVo : attributeVoList) {
                    List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                    for (AttributeVo.DataBean dataBean : dataBeanList) {
                        List<String> row = dataBean.getRow();
                        Map<String, Object> map = convertRowToMap(row);
                        result.add(map);
                    }
                }
            }
        } catch (Exception e) {
            log.error("getRelaEntitys异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(result);
    }

    /**
     * 将 List<String> 转换为 Map<String, Boolean>
     * 每个字符串作为键，值统一设置为 true
     *
     * @param row 需要转换的列表
     * @return 转换后的映射
     */
    private static Map<String, Object> convertRowToMap(List<String> row) {
        Map<String, Object> result = new HashMap<>();
        for (String item : row) {
            result.putAll(JSON.parseObject(item, Map.class));
        }
        return result;
    }

    /**
     * 根据实体code查询实体详情
     *
     * @param entityCode
     * @return
     */
    @Override
    public Response getEntityDetailByEntityCode(String entityCode) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            //根据vertex的id查询vertex
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.queryMatchVertex(spaceName, Collections.singletonList(entityCode))
                    , AttributeVo.class);
            if (attributeVoList.isEmpty()) {
                return Response.failure();
            }
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    Map<String, Object> map = convertRowToMap(row);
                    result.add(map);
                }
            }
        } catch (Exception e) {
            log.error("getEntityDetailByTwinCodeAndEntityCode异常：e={}", e);
            return Response.failure(-1, "查询实体详情异常,e:"+e);
        }
        return Response.success(result);
    }

    /**
     * 根据孪生体code查询孪生体数据
     * @param twinCode
     * @param sortBy
     * @param sortOrder
     * @param pageNum
     * @param pageSize
     * @return
     */
    @Override
    public Response getEntityDataByTwinCode(String twinCode, String sortBy, String sortOrder, int pageNum, int pageSize) {
        //List<Map<String, Object>> result = new ArrayList<>();
        try {
            //根据vertex的id查询vertex
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.getEntityDataByTwinCode(spaceName, twinCode, sortBy, sortOrder, pageNum, pageSize)
                    , AttributeVo.class);
            log.info("getEntityDataByTwinCode attributeVoList={}", JSON.toJSON(attributeVoList));
            if (CollUtil.isEmpty(attributeVoList)) {
                return Response.failure(-1, "没有符合要求的数据");
            }
            return Response.success(attributeVoList);
            /*for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    Map<String, Object> map = convertRowToMap(row);
                    result.add(map);
                }
            }*/
        } catch (Exception e) {
            log.error("getEntityDataByTwinCode异常：e={}", e);
            return Response.failure(-1, "根据孪生体code查询孪生体数据异常,e:"+e);
        }
        //return Response.success(result);
    }

    /**
     * 根据空间和边名称获取标签和vid
     * @param spaceName
     * @param edge
     * @return
     */
    public Response getTagAndVidsFromEdge(String spaceName, String edge) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            //{"code":0,"msg":"请求成功！","data":[{"latencyInUs":24346,"spaceName":"kl_ability_center","data":[{"meta":["[]",null],"row":["[\"twin_entity_DT_1729045807\"]","ENTITY_9db70f5a36b63a18af8168ba0b0e9cea"]},{"meta":["[]",null],"row":["[\"twin_entity_DT_1858354540\"]","ENTITY_801e19fd962f3fd180119f00fe5e139b"]}],"totalNum":0,"columns":["tags(v)","id(v)"],"errors":{"code":0}}]}
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.getTagAndVidsFromEdge(spaceName, edge), AttributeVo.class);
            if (attributeVoList.isEmpty()) {
                return Response.failure();
            }
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    Map<String, Object> map = convertRowToMap(row);
                    result.add(map);
                }
            }
        } catch (Exception e) {
            log.error("getTagAndVidsFromEdge异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(result);
    }

    /**
     * 复制tag表结构生成新tag
     * @param nebulaAbilityCenterCode
     * @param sourceTagName
     * @param targetTagName
     */
    @Override
    public void copyTagDefinition(String nebulaAbilityCenterCode, String sourceTagName, String targetTagName) {
        try {
            //获取创建tag的ngql
            GraphShowInfo graphShowInfo = new GraphShowInfo(spaceName, "tag", sourceTagName);
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showCreateAttributeInfo(graphShowInfo), AttributeVo.class);
            if (attributeVoList.isEmpty()) {
                return;
            }
            for (AttributeVo attributeVo : attributeVoList) {
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                for (AttributeVo.DataBean dataBean : dataBeanList) {
                    List<String> row = dataBean.getRow();
                    /**
                     * 创建tag的ngql，如：
                     * CREATE TAG `twin_entity_DT_1040131149` (
                     *  `abilityCode` string NULL COMMENT "能力中心code",
                     *  `entityId` string NULL COMMENT "孪生体实体id",
                     *  `entityCode` string NOT NULL COMMENT "孪生体实体code",
                     *  `entityName` string NULL COMMENT "孪生体实体名称",
                     *  `alias` string NULL COMMENT "别名"
                     * ) ttl_duration = 0, ttl_col = "", comment = "孪生体实体"
                     */
                    String createTagNgql = row.get(0);
                    //将创建的tag名换为复制的tag名
                    createTagNgql = createTagNgql.replace(sourceTagName, targetTagName);
                    NGQLQueryDto createTagRequest = NGQLQueryDto.builder()
                            .nGQL(createTagNgql)
                            .build();
                    //执行创建tag
                    Response response = this.executeNGQL(createTagRequest);

                    //创建完tag后等待10s待TAG可用
                    log.info("等待10s待tag可用,tag名：{}", targetTagName);
                    Thread.sleep(10000);

                    //给entityName创建索引
                    List<String> propertyNameList = Arrays.asList("entityName");
                    createIndex("tag", targetTagName, propertyNameList);

                }
            }
        } catch (Exception e) {
            log.error("getTagAndVidsFromEdge异常,e={}", e);
        }
    }

    /**
     * 通过vid复制tag数据
     *
     * @param spaceName
     * @param sourceTagName
     * @param targetTagName
     * @param vid
     */
    @Override
    public void copyTagDataByVid(String spaceName, String sourceTagName, String targetTagName, String vid) {
        try {
            //查询源tag中的属性
            List<String> tagColumns = this.getTagColumns(spaceName, sourceTagName);

            // 动态生成插入子图的nGQL字段部分
            StringBuilder fieldBuilder = new StringBuilder();
            StringBuilder valueBuilder = new StringBuilder();
            if (CollUtil.isNotEmpty(tagColumns)) {
                for (int i = 0; i < tagColumns.size(); i++) {
                    if (i > 0) {
                        fieldBuilder.append(",");
                    }
                    fieldBuilder.append(tagColumns.get(i));
                    //最后一个元素
                    if (i == tagColumns.size() - 1){
                        valueBuilder.append("'\"' + coalesce(v.").append(sourceTagName).append(".").append(tagColumns.get(i)).append(", \"\") ");
                    }else{//其它元素
                        valueBuilder.append(" '\"' + coalesce(v.").append(sourceTagName).append(".").append(tagColumns.get(i)).append(", \"\") + '\", ' +\n");
                    }
                }
            }

            String ngql = "MATCH (v:"+sourceTagName+") WHERE id(v) == " + vid;
            // 动态字段接拼：生成插入子图的nGQL, 子图名为: knowledge_【子图实体code】
            ngql += " RETURN 'INSERT VERTEX " + targetTagName + "(" + fieldBuilder.toString() + ") VALUES \"' " +
                    " (' " + valueBuilder.toString() + " + '\\\");' AS insert_stmt";

            log.info("生成插入新tag数据的nGQL={}", ngql);
            NGQLQueryDto ngqlQueryDto = NGQLQueryDto.builder()
                    .nGQL(ngql)
                    .build();
            //取data->data中每个元素的row response={"code":100000,"msg":"请求成功！","data":[{"latencyInUs":20034,"spaceName":"kl_ability_center","data":[{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType,REF_guanxileixing,REF_xianxingyinxing) VALUES \"ENTITY_zhongguo055xingquzhujianqianchuduimahaixia\"->\"ENTITY_meiriaoduikangbei2024donghaiduan\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]},{"row":["INSERT EDGE knowledge_ENTITY_zyctzt(abilityCode,relationCode,relationName,linkType) VALUES \"ENTITY_2024nian7yueyinduduizhongguogangtiezhengsho\"->\"ENTITY_2024nian8yuezhongyinjuxingdi22cibianjingshi\"@0:(\"kl_ability_center\",\"REF_duikang\",\"对抗\",\"O2M\");"]}],"columns":["insertNgql"],"errors":{"code":0}}]}
            Response response = this.executeNGQL(ngqlQueryDto);
            if (Response.success().getCode() == response.getCode()) {
                // 处理返回的row数据,response.getData()=[{"latencyInUs":11791,"spaceName":"kl_ability_center","data":[],"columns":["insertNgql"],"errors":{"code":0}}]
                List<AttributeVo> dataList = (List<AttributeVo>) response.getData();
                if (CollUtil.isNotEmpty(dataList) && dataList.size() == 1) {
                    if (CollUtil.isEmpty(dataList.get(0).getData())) {
                        log.info("createSubKnowledgeGraph-执行ngql={}没有符合条件的数据,不构建子图", ngql);
                    }
                }
            }

        } catch (Exception e) {
            log.error("copyTagDataByVid异常,e={}", e);
        }
    }

    /**
     * 查询图谱关系表属性字段
     * @param request
     * @return
     */
    @Override
    public Response getRelationProperties(KnowledgeGraphEdgeCreateDto request) {
        request.setAbilityCode(spaceName);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            GraphShowInfo graphShowInfo = GraphShowInfo.builder()
                    .space(spaceName)
                    .attribute("edge")
                    .attributeName("knowledge_" + request.getOrganizationEntityCode())//表名：knowledge_【组织实体code】
                    .build();
            //{"code":100000,"message":"请求成功","data":[{"spaceName":"kl_ability_center","latencyInUs":1112,"totalNum":0,"errors":{"code":0},"data":[{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["relationCode","string","YES","NULL","关联code"]},{"meta":[null,null,null,null,null],"row":["relationName","string","YES","NULL","关联名称"]},{"meta":[null,null,null,null,null],"row":["linkType","string","YES","NULL","关联类型"]},{"meta":[null,null,null,null,null],"row":["REF_guanxileixing","string","YES","NULL","关系类型"]},{"meta":[null,null,null,null,null],"row":["REF_xianxingyinxing","string","YES","NULL","显性隐性"]},{"meta":[null,null,null,null,null],"row":["REF_kaishishijian","string","YES","NULL","开始时间"]},{"meta":[null,null,null,null,null],"row":["REF_jieshushijian","string","YES","NULL","结束时间"]},{"meta":[null,null,null,null,null],"row":["REF_guanxiquanzhong","string","YES","NULL","关系权重"]},{"meta":[null,null,null,null,null],"row":["test","string","YES","NULL","test"]},{"meta":[null,null,null,null,null],"row":["REF_ceshiguanxiheshuxingdingyi1010","string","YES","NULL","测试关系和属性定义1010"]},{"meta":[null,null,null,null,null],"row":["REF_ceshiguanxiheshuxingdingyi1017","string","YES","NULL","关系和属性定义测试1017"]}],"columns":["Field","Type","Null","Default","Comment"]}]}
            List<AttributeVo> attributeVoList = graphCommonService.executeJson(NebulaUtil.showAttributeInfo(graphShowInfo), AttributeVo.class);
            if (CollUtil.isEmpty(attributeVoList)) {
                return Response.failure(-1, "没有符合要求的数据");
            }
            //
            List<Map<String, Object>> mapList = convertAttributeVoListToMapList(attributeVoList);
            return Response.success(mapList);
        }catch (Exception e){
            log.error("showKnowledgeGraphEdgeColumns异常：{}", e.getMessage());
            return Response.failure(e.getMessage());
        }
    }

    /**
     * 将AttributeVo列表中的数据转换为List<Map>格式
     * @param attributeVoList 包含数据的AttributeVo列表
     * @return 转换后的List<Map>列表
     */
    public List<Map<String, Object>> convertAttributeVoListToMapList(List<AttributeVo> attributeVoList) {
        List<Map<String, Object>> result = new ArrayList<>();

        //attributeVoList结构：{"code":100000,"message":"请求成功","data":[{"spaceName":"kl_ability_center","latencyInUs":1112,"totalNum":0,"errors":{"code":0},"data":[{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["relationCode","string","YES","NULL","关联code"]},{"meta":[null,null,null,null,null],"row":["relationName","string","YES","NULL","关联名称"]},{"meta":[null,null,null,null,null],"row":["linkType","string","YES","NULL","关联类型"]},{"meta":[null,null,null,null,null],"row":["REF_guanxileixing","string","YES","NULL","关系类型"]},{"meta":[null,null,null,null,null],"row":["REF_xianxingyinxing","string","YES","NULL","显性隐性"]},{"meta":[null,null,null,null,null],"row":["REF_kaishishijian","string","YES","NULL","开始时间"]},{"meta":[null,null,null,null,null],"row":["REF_jieshushijian","string","YES","NULL","结束时间"]},{"meta":[null,null,null,null,null],"row":["REF_guanxiquanzhong","string","YES","NULL","关系权重"]},{"meta":[null,null,null,null,null],"row":["test","string","YES","NULL","test"]},{"meta":[null,null,null,null,null],"row":["REF_ceshiguanxiheshuxingdingyi1010","string","YES","NULL","测试关系和属性定义1010"]},{"meta":[null,null,null,null,null],"row":["REF_ceshiguanxiheshuxingdingyi1017","string","YES","NULL","关系和属性定义测试1017"]}],"columns":["Field","Type","Null","Default","Comment"]}]}
        if (CollUtil.isEmpty(attributeVoList)) {
            return result;
        }
        
        try {
            for (AttributeVo attributeVo : attributeVoList) {
                Map<String, Object> resultMap = new HashMap<>();
                
                // 将columns放入resultMap的"columns"键中，并添加"是否可删除"列
                List<String> columns = attributeVo.getColumns();
                if (CollUtil.isNotEmpty(columns)) {
                    // 添加"是否可删除"列
                    List<String> newColumns = new ArrayList<>(columns);
                    newColumns.add("deletable");
                    resultMap.put("columns", newColumns);
                }
                
                // 处理data部分，改为List<List<String>>，每行数据作为一个数组
                List<List<String>> dataList = new ArrayList<>();
                List<AttributeVo.DataBean> dataBeanList = attributeVo.getData();
                if (CollUtil.isNotEmpty(dataBeanList)) {
                    for (AttributeVo.DataBean dataBean : dataBeanList) {
                        List<String> row = dataBean.getRow();
                        if (CollUtil.isNotEmpty(row)) {
                            // row中包含5个元素：["字段名","数据类型","是否为空","默认值","注释"]
                            // 如果columns存在且与row大小一致，则使用column名称作为key
                            if (CollUtil.isNotEmpty(columns) && columns.size() == row.size()) {
                                // 创建新的行，包含原有数据和删除标志
                                List<String> newRow = new ArrayList<>(row);
                                
                                // 判断row第一个元素是否是abilityCode、relationCode、relationName、linkType
                                // 如果是这些系统字段，则添加"0"（不可删除），否则添加"1"（可删除）
                                String firstElement = row.get(0);
                                if ("abilityCode".equals(firstElement) || 
                                    "relationCode".equals(firstElement) || 
                                    "relationName".equals(firstElement) || 
                                    "linkType".equals(firstElement)) {
                                    newRow.add("0"); // 不可删除
                                } else {
                                    newRow.add("1"); // 可删除
                                }
                                
                                // 将新行添加到dataList中
                                dataList.add(newRow);
                            }
                        }
                    }
                }
                
                // 将处理后的data放入resultMap的"data"键中
                resultMap.put("data", dataList);
                result.add(resultMap);
            }
        } catch (Exception e) {
            log.error("convertAttributeVoListToMapList异常：{}", e.getMessage());
        }
        
        return result;
    }

}
