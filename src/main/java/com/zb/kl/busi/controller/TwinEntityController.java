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
import com.zb.kl.model.DigitalTwinEntityVo;
import com.zb.kl.model.Node;
import com.zb.kl.model.TwinBaseVo;
import com.zb.kl.model.TwinEntityVo;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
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
@RestController
@RequestMapping("/instanceTwin")
public class TwinEntityController {
    private final TwinEntityService entityService;

    private final ObjectMapper objectMapper;

    @ApiOperation(value = "查询孪生体实体列表", notes = "查询孪生体实体列表")
    @GetMapping(value = "/findPage")
    public Response<PageInfo<DigitalTwinEntity>> findPage(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("Twin entity findPage twinEntityQuery : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        PageInfo<DigitalTwinEntity> result = entityService.findPage(twinEntityQuery);

        log.info("Twin entity findPage result [{}]", objectMapper.writeValueAsString(result));

        return Response.success(result);
    }

    @ApiOperation(value = "查询孪生体实体列表", notes = "查询孪生体实体列表")
    @GetMapping(value = "/getDigitalTwinEntity")
    public Response<PageInfo<DigitalTwinEntityRelation>> getDigitalTwinEntity(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("Twin entity getDigitalTwinEntity twinEntityQuery : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        PageInfo<DigitalTwinEntityRelation> result = entityService.getDigitalTwinEntity(twinEntityQuery);

        log.info("Twin entity findPage result [{}]", objectMapper.writeValueAsString(result));

        return Response.success(result);
    }

    @ApiOperation(value = "查询孪生体实体列表", notes = "查询孪生体实体列表")
    @GetMapping(value = "/getDigitalTwinEntityList")
    public Response<List<DigitalTwinEntity>> getDigitalTwinEntityList(TwinEntityQuery twinEntityQuery) throws JsonProcessingException {
        log.info("getDigitalTwinEntityList : [{}]", objectMapper.writeValueAsString(twinEntityQuery));

        List<DigitalTwinEntity> result = entityService.getDigitalTwinEntityList(twinEntityQuery);

        log.info("getDigitalTwinEntityList result [{}]", objectMapper.writeValueAsString(result));
        return Response.success(result);
    }

    @ApiImplicitParam(name = "id", value = "实体id", example = "0fc5295b-c850-4d41-9c20-2473fad8d27b")
    @ApiOperation(value = "根据实体id删除实体", notes = "根据实体id删除实体")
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

    @ApiImplicitParam(name = "arrangeTwinIdList", value = "孪生体实体id集合", example = "")
    @ApiOperation(value = "根据编排后的孪生体id集合查询实体总数", notes = "根据编排后的孪生体id集合查询实体总数")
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

    @ApiOperation(value = "上传图片", notes = "上传图片")
    @PostMapping(value = "/filesUpload/{id}")
    public Response<Boolean> filesUpload(@PathVariable("id") String id, @RequestParam("fileName") String fileName, @RequestBody MultipartFile file) {
        if (file == null || file.isEmpty() || StringUtils.isEmpty(id)) {
            return Response.failure(7, "filesUpload 参数为null");
        }
        return Response.success(entityService.filesUpload(id, fileName, file));
    }

    @ApiOperation(value = "上级组织", notes = "根据领域code和孪生体code获取实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "twinCode", value = "孪生体code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "领域code", dataType = "String", required = true),
    })
    @GetMapping(value = "/getTwinEntityVoList")
    public Response<List<TwinEntityVo>> getTwinEntityVoList(@RequestParam("twinCode") String twinCode, @RequestParam("abilityCode") String abilityCode) {
        if (StringUtils.isEmpty(abilityCode) || StringUtils.isEmpty(twinCode)) {
            return Response.failure(7, "getTwinEntityVoList 参数为null");
        }
        return Response.success(entityService.getTwinEntityVoList(twinCode, abilityCode));
    }

    @ApiOperation(value = "组织树", notes = "根据领域code和孪生体code获取实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "领域code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "queryParam", value = "查询参数", dataType = "String"),
            @ApiImplicitParam(paramType = "query", name = "nodeId", value = "查询参数", dataType = "String"),
    })
    @GetMapping(value = "/organizationTree")
    public Response<List<Node>> organizationTree(String abilityCode, String queryParam, String nodeId) {
        if (StringUtils.isEmpty(abilityCode)) {
            return Response.failure(7, "organizationTree 参数为null");
        }
        return Response.success(entityService.organizationTree(abilityCode, queryParam, nodeId));
    }

    @ApiOperation(value = "根据组织id删除组织数据", notes = "根据组织id删除组织")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "领域code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "id", value = "组织id", dataType = "String", required = true),
    })
    @GetMapping(value = "/deleteOrganization")
    public Response<Boolean> deleteOrganization(String abilityCode, String id) {
        boolean result = entityService.deleteOrganization(abilityCode, id);
        if (!result) {
            return Response.failure(8, "该组织下有元素实体，不可以删除！");
        }
        return Response.success("删除成功！");
    }

    @ApiOperation(value = "根据实体id查询实体详情", notes = "根据实体id查询实体详情")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "id", value = "实体id", dataType = "String", required = true)
    })
    @GetMapping(value = "/entityDetails")
    public Response<DigitalTwinEntity> entityDetails(String id) {
        return Response.success(entityService.entityDetailsById(id));
    }

    @ApiOperation(value = "根据实体code查询实体详情", notes = "根据实体code查询实体详情")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "code", value = "实体code", dataType = "String", required = true)
    })
    @GetMapping(value = "/entityDetailsByCode")
    public Response<DigitalTwinEntity> entityDetailsByCode(String code) {
        return Response.success(entityService.entityDetailsByCode(code));
    }

    @ApiOperation(value = "所属孪生体", notes = "获取元素实体下的所有孪生体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value= "能力code", dataType = "STRING", required = true)
    })
    @GetMapping(value = "/getAllElementTwin")
    public Response<List<TwinBaseVo>> getAllElementTwin(String abilityCode) {
        if (abilityCode == null) {
            return Response.failure(7, "getAllElementTwin 参数为null");
        }
        return Response.success(entityService.getAllElementTwin(abilityCode));
    }

    @ApiOperation(value = "实体数量", notes = "根据能力code查询实体数量")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true)
    })
    @GetMapping(value = "/countEntityByAbilityCode")
    public Response<Long> countEntityByAbilityCode(String abilityCode) {
        return Response.success(entityService.countEntityByAbilityCode(abilityCode));
    }

    @ApiOperation(value = "根据孪生体code获取对应的实体", notes = "根据孪生体code获取对应的实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "twinCodes", value = "孪生体code列表", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityType", value = "实体类型", dataType = "String", required = true)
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

    @ApiOperation(value = "获取领域下的所有实体", notes = "包括组织实体和元素实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true)
    })
    @GetMapping(value = "/getAbilityAllEntity")
    public Response<List<TwinEntityVo>> getAbilityAllEntity(String abilityCode) {
        return Response.success(entityService.getAbilityAllEntity(abilityCode));
    }

    @ApiOperation(value = "获取领域下除去当前、关联后的所有元素实体", notes = "获取领域下除去当前、关联后的所有元素实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "currentTwinCode", value = "当前孪生体code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "currentEntityCode", value = "当前实体code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityName", value = "查询实体名称，模糊搜索", dataType = "String")
    })
    @GetMapping(value = "/queryOtherEntities")
    public Response<Map<String, Object>> queryOtherEntities(String abilityCode, String currentTwinCode, String currentEntityCode, String entityName) {
        return Response.success(entityService.queryOtherEntities(abilityCode, currentTwinCode, currentEntityCode, entityName));
    }

    @ApiOperation(value = "保存实体别名", notes = "保存实体别名")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "entityAlias", value = "别名列表", dataType = "json", required = true)
    })
    @PostMapping(value = "/saveEntityAlias")
    public Response<Object> saveEntityAlias(@RequestBody EntityAlias entityAlias) {
        if (entityAlias == null) {
            return Response.failure(COMMON_FAILED, "saveEntityAlias 参数为null");
        }
        if (CollUtil.isEmpty(entityAlias.getAlias())) {
            return Response.failure(COMMON_FAILED, "saveEntityAlias 别名 参数为null");
        }
        Set<String> aliasSet = entityService.saveEntityAlias(entityAlias);
        String aliasStr = "";
        if (!aliasSet.isEmpty()) {
            aliasStr = CollUtil.join(aliasSet, ",");
            return Response.failure(COMMON_FAILED, aliasStr + "，别名已存在");
        }
        return Response.success();
    }

    @ApiOperation(value = "获取实体别名列表", notes = "获取实体别名列表")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "entityId", value = "实体id", dataType = "String", required = true)
    })
    @GetMapping(value = "/getEntityAliasList")
    public Response<List<DigitalTwinEntityAlias>> getEntityAlias(String entityId) {
        return Response.success(entityService.getEntityAlias(entityId));
    }

    @ApiOperation(value = "获取组织节点下所有元素数据", notes = "获取组织节点下所有元素数据（包括了当前节点下所有子节点）")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "organizationId", value = "组织id", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "pageNo", value = "当前页数", dataType = "Long", required = true),
            @ApiImplicitParam(paramType = "query", name = "pageSize", value = "每页条数", dataType = "Long", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityNameParam", value = "查询条件，实体名称", dataType = "String")
    })
    @GetMapping(value = "/getEntityByOrganization")
    public Response<PageInfo<DigitalTwinEntityRelation>> getEntityByOrganization(String abilityCode, String organizationId, Long pageNo, Long pageSize, String entityNameParam) {
        log.info("getEntityByOrganization abilityCode={}, organizationId={}, pageNo={}, pageSize={}, entityNameParam={}", abilityCode, organizationId, pageNo, pageSize, entityNameParam);
        return Response.success(entityService.getEntityByOrganization(abilityCode, organizationId, pageNo, pageSize, entityNameParam));
    }

    @ApiOperation(value = "获取组织节点下所有元素数据",notes = "获取组织节点下所有元素数据（包括了当前节点下所有子节点）")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "organizationIds", value = "组织id，多个以逗号分割", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityIds", value = "管理中心实体id,多个以逗号分割", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityType", value = "实体类型，1：组织实体，2：元素实体", dataType = "Integer", required = true),
            @ApiImplicitParam(paramType = "query", name = "relationCode", value = "关系Code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "relationName", value = "关系名称", dataType = "String", required = true),
    })
    @GetMapping(value = "/manageCenterAddEntity")
    public Response<Object> manageCenterAddEntity(String abilityCode, String organizationIds, String entityIds, Integer entityType, String relationCode, String relationName){
        return entityService.manageCenterAddEntity(abilityCode, organizationIds, entityIds, entityType, relationCode, relationName);
    }

    @ApiOperation(value = "获取组织节点下所有元素数据",notes = "获取组织节点下所有元素数据（包括了当前节点下所有子节点）")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityId", value = "管理中心实体id", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityType", value = "实体类型，1：组织实体，2：元素实体", dataType = "Integer", required = true),
            @ApiImplicitParam(paramType = "query", name = "organizationIds", value = "组织id，多个以逗号分割", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "alias", value = "别名，多个以逗号分割", dataType = "String", required = true)
    })
    @GetMapping(value = "/updateManageCenterEntity")
    public Response<Object> updateManageCenterEntity(String abilityCode, String entityId, Integer entityType, String organizationIds, String alias){
        return entityService.updateManageCenterEntity(abilityCode, entityId, entityType, organizationIds, alias);
    }

    @ApiOperation(value = "删除实体",notes = "删除从管理中心添加的实体")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "abilityCode", value = "能力code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "entityId", value = "组织id，多个以逗号分割", dataType = "String", required = true)
    })
    @GetMapping(value = "/removeManageCenterEntity")
    public Response<Object> removeManageCenterEntity(String abilityCode, String entityId){
        return entityService.removeManageCenterEntity(abilityCode, entityId);
    }

    @ApiOperation(value = "删除数据表", notes = "删除数据表")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "twinCode", value = "孪生体code", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "propCodes", value = "属性code，多个以逗号分割", dataType = "String", required = true)
    })
    @GetMapping(value = "/deleteDataTable")
    public Response<Void> deleteDataTable(String twinCode, String propCodes) {
        entityService.deleteDataTable(twinCode, propCodes);
        return Response.success();
    }

    @ApiOperation(value = "查询实体重名", notes = "查询实体重名")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query", name = "entityName", value = "实体名称", dataType = "String", required = true),
            @ApiImplicitParam(paramType = "query", name = "userId", value = "用户id", dataType = "String", required = true)
    })
    @GetMapping(value = "/doubleNameCheck")
    public Response<Void> doubleNameCheck(String entityName, String userId) {
        if(entityService.doubleNameCheck(entityName, userId)){
            return Response.failure("实体名称重复");
        }
        return Response.success();
    }
}
