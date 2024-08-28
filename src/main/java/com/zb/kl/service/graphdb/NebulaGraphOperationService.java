package com.zb.kl.service.graphdb;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.graphdb.GraphDBOperations;
import com.zb.kl.nebulagraph.dto.*;
import com.zb.kl.nebulagraph.service.GraphCommonService;
import com.zb.kl.nebulagraph.service.SpaceService;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.nebulagraph.vo.CommonVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;


/**
 * NebulaGraph图数据库操作类
 */
@Slf4j
@Service
public class NebulaGraphOperationService extends GraphDBOperations {

    @Resource
    SpaceService spaceService;
    @Resource
    GraphCommonService graphCommonService;

    /**
     * 创建能力中心
     * @param request
     * @return
     */
    @Override
    public Response createAbilityCenter(AbilityCenterCreateDto request) {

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
            if (list.isEmpty()){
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
        List<CommonVo> list = null;
        try {
            GraphCreateSpace graphCreateSpace = GraphCreateSpace.builder()
                    .space(request.getAbilityCode())
                    .build();
            list = spaceService.dropSpace(graphCreateSpace);
            if (list.isEmpty()){
                return Response.failure();
            }
        } catch (Exception e) {
            log.error("deleteAbilityCenter异常,e={}", e);
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 创建孪生体实体表
     * @param request
     * @return
     */
    @Override
    public Response createTwinEntity(TwinEntityCreateDto request) {
        List list = null;
        try {
            // 孪生体实体表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            propertyList.add(new PropertyBean("twin_id", "string", "孪生体id", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("twin_code", "string", "孪生体code", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("twin_name", "string", "孪生体名称", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("entity_code", "string", "孪生体实体code", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("entity_name", "string", "孪生体实体名称", "NULL", "NULL"));
            propertyList.add(new PropertyBean("property_id", "string", "孪生体属性id", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("property_code", "string", "孪生体属性code", "NOT NULL", "NULL"));
            propertyList.add(new PropertyBean("property_name", "string", "孪生体属性名称", "NULL", "NULL"));


            GraphCreateTagEdge graphCreateTagEdge = GraphCreateTagEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagEdgeName("twin_entity_" + request.getTwinId())//表名：twimin_entity_ + 孪生体id
                    .tagEdgeComment("孪生体实体")
                    .propertyList(propertyList)//字段
                    .type("tag")
                    .color("")
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createTagEdge(graphCreateTagEdge), CommonVo.class);
            if (list.isEmpty()){
                return Response.failure();
            }
        } catch (Exception e) {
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
    public Response deleteTwinEntity(TwinEntityCreateDto request) {
        List list = null;
        try {
            GraphDropTag graphDropTag = GraphDropTag.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagName("twin_entity_" + request.getTwinId())//表名：twimin_entity_ + 孪生体id
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.dropTag(graphDropTag), CommonVo.class);
            if (list.isEmpty()){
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
        List list = null;
        try {
            // 孪生体实体关联表字段
            List<PropertyBean> propertyList = new ArrayList<>();
            propertyList.add(new PropertyBean("relation_code", "string", "关联code", "NOT NULL", "NULL"));

            GraphCreateTagEdge graphCreateTagEdge = GraphCreateTagEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .tagEdgeName("twin_entity_rela_" + request.getTwinId())//表名：twin_entity_rela_ + 孪生体id
                    .tagEdgeComment("孪生体实体关系")
                    .propertyList(propertyList)//字段
                    .type("edge")
                    .color("")
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createTagEdge(graphCreateTagEdge), CommonVo.class);
            if (list.isEmpty()){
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
    public Response insertTwinEntityData(TwinEntityDataInsertDto request) {
        List list = null;
        try {
            String vidType = graphCommonService.getVidType(request.getAbilityCode());

            List<String> tagList = new ArrayList<>();
            tagList.add("twin_id");
            tagList.add("twin_code");
            tagList.add("twin_name");
            tagList.add("entity_code");
            tagList.add("entity_name");
            tagList.add("property_id");
            tagList.add("property_code");
            tagList.add("property_name");

            List<Object> tagValueList = new ArrayList<>();
            tagValueList.add(request.getTwinId());
            tagValueList.add(request.getTwinCode());
            tagValueList.add(request.getTwinName());
            tagValueList.add(request.getEntityCode());
            tagValueList.add(request.getEntityName());
            tagValueList.add(request.getPropertyId());
            tagValueList.add(request.getPropertyCode());
            tagValueList.add(request.getPropertyName());

            GraphCreateVertex graphCreateVertex = GraphCreateVertex.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .pointKey(request.getEntityCode()+"_"+request.getPropertyCode())//主键,entityCode+propertyId
                    .tagName("twin_entity_" + request.getTwinId())//表名：twimin_entity_ + 孪生体id
                    .tagList(tagList)//要插入的字段
                    .tagValueList(tagValueList)//要插入的字段的值,顺序要和字段一致
                    .build();
            list = graphCommonService.executeJson(NebulaUtil.createPoint(graphCreateVertex, vidType), CommonVo.class);
            if (list.isEmpty()){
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
    public Response insertTwinEntityRelaData(@RequestBody TwinEntityRelaDataInsertDto request) {
        List list = null;
        try {
            List<String> edgeList = new ArrayList<>();
            edgeList.add("relation_code");

            List<Object> edgeValueList = new ArrayList<>();
            edgeValueList.add(request.getRelationCode());

            GraphInsertEdge graphInsertEdge = GraphInsertEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinId())//表名：twin_entity_rela_ + 孪生体id
                    .srcVid(request.getTwinId())
                    .dstVid(request.getRelaTwinId())
                    .edgeList(edgeList)
                    .edgeValueList(edgeValueList)
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.insertEdge(graphInsertEdge,vidType), CommonVo.class);
            if (list.isEmpty()){
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

    /**
     * 更新孪生体实体关系数据
     * @param request
     * @return
     */
    public Response updateTwinEntityRelaData(@RequestBody TwinEntityRelaDataUpdateDto request) {
        List list = null;
        try {
            List<String> edgeList = new ArrayList<>();
            edgeList.add("relation_code");

            List<Object> edgeValueList = new ArrayList<>();
            edgeValueList.add(request.getRelationCode());

            GraphUpdateEdge graphUpdateEdge = GraphUpdateEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinId())//表名：twin_entity_rela_ + 孪生体id
                    .srcVid(request.getTwinId())
                    .dstVid(request.getRelaTwinId())
                    .edgeList(edgeList)
                    .edgeValueList(edgeValueList)
                    .build();
            String vidType = graphCommonService.getVidType(graphUpdateEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.updateEdge(graphUpdateEdge,vidType), CommonVo.class);
            if (list.isEmpty()){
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
    public Response deleteTwinEntityRelaData(@RequestBody TwinEntityRelaDataDeleteDto request) {
        List list = null;
        try {
            GraphDeleteEdge graphInsertEdge = GraphDeleteEdge.builder()
                    .space(request.getAbilityCode())//能力中心code
                    .edgeName("twin_entity_rela_" + request.getTwinId())//表名：twin_entity_rela_ + 孪生体id
                    .srcVid(request.getTwinId())
                    .dstVid(request.getRelaTwinId())
                    .build();
            String vidType = graphCommonService.getVidType(graphInsertEdge.getSpace());
            list = graphCommonService.executeJson(NebulaUtil.deleteEdge(graphInsertEdge,vidType), CommonVo.class);
            if (list.isEmpty()){
                return Response.failure();
            }
        } catch (Exception e) {
            return Response.failure(e.getMessage());
        }
        return Response.success(list);
    }

}
