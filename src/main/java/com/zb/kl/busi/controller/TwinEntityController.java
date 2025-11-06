package com.zb.kl.busi.controller;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityAlias;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.entity.dto.EntityAlias;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeDataInsertDto;
import com.zb.kl.model.DigitalTwinEntityVo;
import com.zb.kl.model.Node;
import com.zb.kl.model.TwinBaseVo;
import com.zb.kl.model.TwinEntityVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.zb.kl.kldtcommons.utils.response.Response.COMMON_FAILED;

/**
 * @date 2024/8/1 10:06
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@RequiredArgsConstructor
@Slf4j
@Tag(name = "孪生体实体操作", description = "孪生体实体操作")
@RestController
@RequestMapping("/instanceTwin")
public class TwinEntityController {
    private final TwinEntityService entityService;

    private final ObjectMapper objectMapper;

    @Operation(summary = "查询孪生体实体列表",
            description = "查询孪生体实体列表")
    @GetMapping(value = "/findPage")
    public Response<PageInfo<DigitalTwinEntity>> findPage(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("Twin entity findPage twinEntityQuery : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        PageInfo<DigitalTwinEntity> result = entityService.findPage(twinEntityQuery);

        log.info("Twin entity findPage result [{}]", objectMapper.writeValueAsString(result));

        return Response.success(result);
    }

    @Operation(summary = "查询孪生体实体列表",
            description = "查询孪生体实体列表")
    @GetMapping(value = "/getDigitalTwinEntity")
    public Response<PageInfo<DigitalTwinEntityRelation>> getDigitalTwinEntity(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("Twin entity getDigitalTwinEntity twinEntityQuery : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        PageInfo<DigitalTwinEntityRelation> result = entityService.getDigitalTwinEntity(twinEntityQuery);

        log.info("Twin entity findPage result [{}]", objectMapper.writeValueAsString(result));

        return Response.success(result);
    }

    @Operation(summary = "查询孪生体实体列表", description = "查询孪生体实体列表")
    @GetMapping(value = "/getDigitalTwinEntityList")
    public Response<List<DigitalTwinEntity>> getDigitalTwinEntityList(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("getDigitalTwinEntityList : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        List<DigitalTwinEntity> result = entityService.getDigitalTwinEntityList(twinEntityQuery);

        log.info("getDigitalTwinEntityList result [{}]", objectMapper.writeValueAsString(result));
        return Response.success(result);
    }

    @Operation(summary = "根据实体id删除实体",
            description = "根据实体id删除实体",
            parameters = {
                    @Parameter(name = "id", description = "实体id", required = true, example = "0fc5295b-c850-4d41-9c20-2473fad8d27b")
            })
    @GetMapping(value = "/deleteById")
    public Response<Void> deleteById(@RequestParam("id") String id) {
        log.info("Twin entity deleteById id : [{}]", id);
        String[] ids = id.split(",");
        for (String str : ids) {
            entityService.deleteById(str);
        }
        log.info("Twin entity deleteById completed.");

        return Response.success();
    }

    @Operation(summary = "根据实体id删除实体",
            description = "根据实体id删除实体",
            parameters = {
                    @Parameter(name = "id", description = "实体id", required = true, example = "0fc5295b-c850-4d41-9c20-2473fad8d27b")
            })
    @PostMapping(value = "/deleteEntityByCode")
    public Response<Void> deleteEntityByCode(@RequestBody List<String> entityCodeList) {
        log.info("Twin entity deleteEntityByCode entityCode : [{}]", entityCodeList);
        for (String entityCode : entityCodeList) {
            entityService.deleteEntityByCode(entityCode);
        }
        log.info("Twin entity deleteEntityByCode completed.");

        return Response.success();
    }

    @Operation(summary = "根据编排后的孪生体id集合查询实体总数",
            description = "根据编排后的孪生体id集合查询实体总数",
            parameters = {
                    @Parameter(name = "arrangeTwinIdList", description = "孪生体实体id集合", required = true)
            })
    @PostMapping(value = "/countTwinEntity")
    public Response<Long> countTwinEntity(@RequestBody List<String> arrangeTwinIdList) {
        if (CollUtil.isEmpty(arrangeTwinIdList)) {
            log.error("ArrangeTwinIdList cannot be blank.");

            throw CommonException.error("ArrangeTwinIdList cannot be blank.");
        }

        log.info("Twin entity countTwinEntity arrangeTwinIdList : {}", arrangeTwinIdList);

        Long twinEntityNum = entityService.countTwinEntity(arrangeTwinIdList);

        log.info("Twin entity countTwinEntity num is [{}].", twinEntityNum);

        return Response.success(twinEntityNum);
    }

    @Operation(summary = "上传图片", description = "上传图片")
    @PostMapping(value = "/filesUpload/{id}")
    public Response<Boolean> filesUpload(@PathVariable("id") String id, @RequestParam("fileName") String fileName, @RequestBody MultipartFile file) {
        if (file == null || file.isEmpty() || StringUtils.isEmpty(id)) {
            return Response.failure(7, "filesUpload 参数为null");
        }
        return Response.success(entityService.filesUpload(id, fileName, file));
    }

    @Operation(summary = "上级组织",
            description = "根据领域code和孪生体code获取实体",
            parameters = {
                    @Parameter(name = "twinCode", description = "孪生体code", required = true),
                    @Parameter(name = "abilityCode", description = "领域code", required = true)
            })
    @GetMapping(value = "/getTwinEntityVoList")
    public Response<List<TwinEntityVo>> getTwinEntityVoList(@RequestParam("twinCode") String twinCode, @RequestParam("abilityCode") String abilityCode) {
        if (StringUtils.isEmpty(abilityCode) || StringUtils.isEmpty(twinCode)) {
            return Response.failure(7, "getTwinEntityVoList 参数为null");
        }
        return Response.success(entityService.getTwinEntityVoList(twinCode, abilityCode));
    }

    @Operation(summary = "组织树",
            description = "根据领域code和孪生体code获取实体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "领域code", required = true),
                    @Parameter(name = "queryParam", description = "查询参数", required = false),
                    @Parameter(name = "nodeId", description = "查询参数", required = false)
            })
    @GetMapping(value = "/organizationTree")
    public Response<List<Node>> organizationTree(String abilityCode, String queryParam, String nodeId) {
        if (StringUtils.isEmpty(abilityCode)) {
            return Response.failure(7, "organizationTree 参数为null");
        }
        return Response.success(entityService.organizationTree(abilityCode, queryParam, nodeId));
    }

    @Operation(summary = "根据组织id删除组织数据",
            description = "根据组织id删除组织",
            parameters = {
                    @Parameter(name = "abilityCode", description = "领域code", required = true),
                    @Parameter(name = "id", description = "组织id", required = true)
            })
    @GetMapping(value = "/deleteOrganization")
    public Response<Boolean> deleteOrganization(String abilityCode, String id) {
        boolean result = entityService.deleteOrganization(abilityCode, id);
        if (!result) {
            return Response.failure(8, "该组织下有元素实体，不可以删除！");
        }
        return Response.success("删除成功！");
    }

    @Operation(summary = "根据实体id查询实体详情",
            description = "根据实体id查询实体详情",
            parameters = {
                    @Parameter(name = "id", description = "实体id", required = true)
            })
    @GetMapping(value = "/entityDetails")
    public Response<DigitalTwinEntity> entityDetails(String id) {
        return Response.success(entityService.entityDetailsById(id));
    }

    @Operation(summary = "根据实体code查询实体详情",
            description = "根据实体code查询实体详情",
            parameters = {
                    @Parameter(name = "code", description = "实体code", required = true)
            })
    @GetMapping(value = "/entityDetailsByCode")
    public Response<DigitalTwinEntity> entityDetailsByCode(String code) {
        return Response.success(entityService.entityDetailsByCode(code));
    }

    @Operation(summary = "所属孪生体",
            description = "获取元素实体下的所有孪生体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true)
            })
    @GetMapping(value = "/getAllElementTwin")
    public Response<List<TwinBaseVo>> getAllElementTwin(String abilityCode) {
        if (abilityCode == null) {
            return Response.failure(7, "getAllElementTwin 参数为null");
        }
        return Response.success(entityService.getAllElementTwin(abilityCode));
    }

    @Operation(summary = "实体数量",
            description = "根据能力code查询实体数量",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true)
            })
    @GetMapping(value = "/countEntityByAbilityCode")
    public Response<Long> countEntityByAbilityCode(String abilityCode) {
        return Response.success(entityService.countEntityByAbilityCode(abilityCode));
    }

    @Operation(summary = "根据孪生体code获取对应的实体",
            description = "根据孪生体code获取对应的实体",
            parameters = {
                    @Parameter(name = "twinCodes", description = "孪生体code列表", required = true),
                    @Parameter(name = "entityType", description = "实体类型", required = true)
            })
    @GetMapping(value = "/getEntityByTwinCodes")
    public Response<List<DigitalTwinEntityVo>> getEntityByTwinCodes(String twinCodes, Integer entityType) {
        String[] twinCodeArray = twinCodes.split(",");
        List<String> twinCodeList = Arrays.asList(twinCodeArray);
        List<DigitalTwinEntityVo> list = entityService.getEntityByTwinCodes(twinCodeList, entityType);
        if (list == null) {
            return Response.failure();
        }
        return Response.success(list);
    }

    @Operation(summary = "获取领域下的所有实体",
            description = "包括组织实体和元素实体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true)
            })
    @GetMapping(value = "/getAbilityAllEntity")
    public Response<List<TwinEntityVo>> getAbilityAllEntity(String abilityCode) {
        return Response.success(entityService.getAbilityAllEntity(abilityCode));
    }

    @Operation(summary = "获取领域下除去当前、关联后的所有元素实体",
            description = "获取领域下除去当前、关联后的所有元素实体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true),
                    @Parameter(name = "currentTwinCode", description = "当前孪生体code", required = true),
                    @Parameter(name = "currentEntityCode", description = "当前实体code", required = true),
                    @Parameter(name = "entityName", description = "查询实体名称，模糊搜索", required = false)
            })
    @GetMapping(value = "/queryOtherEntities")
    public Response<Map<String, Object>> queryOtherEntities(String abilityCode, String currentTwinCode, String currentEntityCode, String entityName) {
        return Response.success(entityService.queryOtherEntities(abilityCode, currentTwinCode, currentEntityCode, entityName));
    }

    @Operation(summary = "保存实体别名",
            description = "保存实体别名",
            parameters = {
                    @Parameter(name = "entityAlias", description = "别名列表", required = true)
            })
    @PostMapping(value = "/saveEntityAlias")
    public Response<Object> saveEntityAlias(@RequestBody EntityAlias entityAlias) {
        if (entityAlias == null) {
            return Response.failure(COMMON_FAILED, "saveEntityAlias 参数为null");
        }
        Set<String> aliasSet = entityService.saveEntityAlias(entityAlias);
        String aliasStr = "";
        if (!aliasSet.isEmpty()) {
            aliasStr = CollUtil.join(aliasSet, ",");
            return Response.failure(COMMON_FAILED, aliasStr + "，别名已存在");
        }
        return Response.success();
    }

    @Operation(summary = "获取实体别名列表",
            description = "获取实体别名列表",
            parameters = {
                    @Parameter(name = "entityId", description = "实体id", required = true)
            })
    @GetMapping(value = "/getEntityAliasList")
    public Response<List<DigitalTwinEntityAlias>> getEntityAlias(String entityId) {
        return Response.success(entityService.getEntityAlias(entityId));
    }

    @Operation(summary = "获取组织节点下所有元素数据",
            description = "获取组织节点下所有元素数据（包括了当前节点下所有子节点）",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true),
                    @Parameter(name = "organizationId", description = "组织id", required = true),
                    @Parameter(name = "pageNo", description = "当前页数", required = true),
                    @Parameter(name = "pageSize", description = "每页条数", required = true),
                    @Parameter(name = "entityNameParam", description = "查询条件，实体名称", required = false)
            })
    @GetMapping(value = "/getEntityByOrganization")
    public Response<PageInfo<DigitalTwinEntityRelation>> getEntityByOrganization(String abilityCode, String organizationId, Long pageNo, Long pageSize, String entityNameParam) {
        log.info("getEntityByOrganization abilityCode={}, organizationId={}, pageNo={}, pageSize={}, entityNameParam={}", abilityCode, organizationId, pageNo, pageSize, entityNameParam);
        return Response.success(entityService.getEntityByOrganization(abilityCode, organizationId, pageNo, pageSize, entityNameParam));
    }

    @Operation(summary = "管理中心实体添加到能力中心", description = "管理中心实体添加到能力中心",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true),
                    @Parameter(name = "organizationIds", description = "组织id，多个以逗号分割", required = true),
                    @Parameter(name = "entityIds", description = "管理中心实体id,多个以逗号分割", required = true),
                    @Parameter(name = "entityType", description = "实体类型，1：组织实体，2：元素实体", required = true),
                    @Parameter(name = "relationCode", description = "关系Code", required = true),
                    @Parameter(name = "relationName", description = "关系名称", required = true)
            })
    @GetMapping(value = "/manageCenterAddEntity")
    public Response<Object> manageCenterAddEntity(String abilityCode, String organizationIds, String entityIds, Integer entityType, String relationCode, String relationName) {
        return entityService.manageCenterAddEntity(abilityCode, organizationIds, entityIds, entityType, relationCode, relationName);
    }

    @Operation(summary = "更新管理中心实体", description = "更新管理中心实体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true),
                    @Parameter(name = "entityId", description = "管理中心实体id", required = true),
                    @Parameter(name = "entityType", description = "实体类型，1：组织实体，2：元素实体", required = true),
                    @Parameter(name = "organizationIds", description = "组织id，多个以逗号分割", required = true),
                    @Parameter(name = "alias", description = "别名，多个以逗号分割", required = true)
            })
    @GetMapping(value = "/updateManageCenterEntity")
    public Response<Object> updateManageCenterEntity(String abilityCode, String entityId, Integer entityType, String organizationIds, String alias) {
        return entityService.updateManageCenterEntity(abilityCode, entityId, entityType, organizationIds, alias);
    }

    @Operation(summary = "删除实体",description = "删除从管理中心添加的实体",
            parameters = {
                    @Parameter(name = "abilityCode", description = "能力code", required = true),
                    @Parameter(name = "entityId", description = "管理中心实体id", required = true)
            })
    @GetMapping(value = "/removeManageCenterEntity")
    public Response<Object> removeManageCenterEntity(String abilityCode, String entityId) {
        return entityService.removeManageCenterEntity(abilityCode, entityId);
    }

    @Operation(summary = "删除数据表", description = "删除数据表",
            parameters = {
                    @Parameter(name = "twinCode", description = "孪生体code", required = true),
                    @Parameter(name = "propCodes", description = "属性code，多个以逗号分割", required = true)
            })
    @GetMapping(value = "/deleteDataTable")
    public Response<Void> deleteDataTable(String twinCode, String propCodes) {
        entityService.deleteDataTable(twinCode, propCodes);
        return Response.success();
    }

    @Operation(summary = "查询实体重名", description = "查询实体重名",
            parameters = {
                    @Parameter(name = "entityName", description = "实体名称", required = true),
                    @Parameter(name = "userId", description = "用户id", required = true),
                    @Parameter(name = "twinCode", description = "孪生体code", required = false),
            })
    @GetMapping(value = "/doubleNameCheck")
    public Response<Void> doubleNameCheck(String entityName, String userId, String twinCode) {
        if(entityService.doubleNameCheck(entityName, userId, twinCode)){
            return Response.failure("实体名称重复");
        }
        return Response.success();
    }

    @Operation(summary = "查询实体重名", description = "查询某个领域内元素或者组织实体名称是否重复",
            parameters = {
                    @Parameter(name = "abilityCode", description = "领域code", required = true),
                    @Parameter(name = "entityName", description = "实体名称", required = true),
                    @Parameter(name = "entityType", description = "1：组织实体，2：元素实体", required = true),
            })
    @GetMapping(value = "/orgNameCheck")
    public Response<Object> orgNameCheck(String abilityCode, String entityName, Integer entityType) {
        return Response.success(entityService.orgNameCheck(abilityCode, entityName, entityType));
    }

    @Operation(summary = "查询实体属性列表", description = "查询实体属性列表",
            parameters = {
                    @Parameter(name = "abilityCode", description = "领域code", required = true),
                    @Parameter(name = "twinCode", description = "孪生体code", required = true),
                    @Parameter(name = "pageNo", description = "当前页数", required = true),
                    @Parameter(name = "pageSize", description = "每页显示条数", required = true),
                    @Parameter(name = "entityType", description = "1：组织实体，2：元素实体", required = true),
                    @Parameter(name = "organizationCode", description = "组织code", required = true)
            })
    @GetMapping(value = "/getTwinEntityProperty")
    public Response<Object> getTwinEntityProperty(TwinEntityQuery query) {
        return Response.success(entityService.getTwinEntityProperty(query));
    }

    @Operation(summary = "查询实体属性详情", description = "查询实体属性详情",
            parameters = {
                    @Parameter(name = "entityId", description = "实体id", required = true),
                    @Parameter(name = "propertyCode", description = "属性code", required = true)
            })
    @GetMapping(value = "/entityPropertyDetails")
    public Response<Object> entityPropertyDetails(String entityId, String propertyCode){
        return Response.success(entityService.entityPropertyDetails(entityId, propertyCode));
    }

    @Operation(summary = "实体名称模糊查询", description = "实体名称模糊查询",
            parameters = {
                    @Parameter(name = "entityName", description = "实体名称", required = true),
                    @Parameter(name = "pageNo", description = "当前页数", required = true),
                    @Parameter(name = "pageSize", description = "每页显示条数", required = true)
            })
    @GetMapping(value = "/dimEntityName")
    public Response<Object> dimEntityName(String entityName, Long pageNo, Long pageSize){
        return Response.success(entityService.dimEntityName(entityName, pageNo, pageSize));
    }

    @Operation(summary = "实体属性添加向量库", description = "实体属性添加向量库",
            parameters = {
                    @Parameter(name = "entityId", description = "实体id", required = true)
            })
    @GetMapping(value = "/entityPropertyToVectorDB")
    public Response<Object> entityPropertyToVectorDB(String entityId){
        entityService.entityPropertyToVectorDB(entityId);
        return Response.success();
    }

    @Operation(summary = "添加实体关系",description = "添加实体关系（此关系没有入图库）")
    @PostMapping(value = "/addUpdateEntityRela")
    public Response<Void> addUpdateEntityRela(String abilityCode, String twinCode, @RequestBody KnowledgeGraphEdgeDataInsertDto dto){
        if(entityService.addUpdateEntityRela(abilityCode, twinCode, dto)){
            return Response.success();
        }
        return Response.failure();
    }

    @Operation(summary = "相似性检测", description = "相似性检测",
            parameters = {
                    @Parameter(name = "entityCode", description = "实体code", required = true)
            })
    @GetMapping(value = "/similarityDetection")
    public Response<Void> similarityDetection(String entityCode){
        entityService.similarityDetection(entityCode);
        return Response.success();
    }

}
