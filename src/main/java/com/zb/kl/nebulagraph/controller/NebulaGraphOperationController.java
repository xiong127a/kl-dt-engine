package com.zb.kl.nebulagraph.controller;


import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@Api(tags = "Nubela控制器")
@RequestMapping("/nebulaController")
public class NebulaGraphOperationController {

    @Resource
    NebulaGraphOperationService nebulaGraphOperationService;

    @PostMapping("/createAbilityCenter")
    @ApiOperation("创建能力中心")
    public Response createAbilityCenter(@RequestBody AbilityCenterCreateDto request) {
        return nebulaGraphOperationService.createAbilityCenter(request);
    }

    @PostMapping("/deleteAbilityCenter")
    @ApiOperation("删除能力中心")
    public Response deleteAbilityCenter(@RequestBody AbilityCenterCreateDto request) {
        return nebulaGraphOperationService.deleteAbilityCenter(request);
    }

    @PostMapping("/createTwinEntity")
    @ApiOperation("创建孪生体实体表")
    public Response createTwinEntity(@RequestBody TwinEntityCreateDto request) {
        return nebulaGraphOperationService.createTwinEntity(request);
    }

    @PostMapping("/deleteTwinEntity")
    @ApiOperation("删除孪生体实体表")
    public Response deleteTwinEntity(@RequestBody TwinEntityCreateDto request) {
        return nebulaGraphOperationService.deleteTwinEntity(request);
    }

    @PostMapping("/insertTwinEntityData")
    @ApiOperation("孪生体实体数据保存入参")
    public Response insertTwinEntityData(@RequestBody TwinEntityDataInsertDto request) {
        return nebulaGraphOperationService.insertTwinEntityData(request);
    }

    @PostMapping("/createTwinEntityRela")
    @ApiOperation("创建孪生体实体关系表")
    public Response createTwinEntityRela(@RequestBody TwinEntityRelaCreateDto request) {
        return nebulaGraphOperationService.createTwinEntityRela(request);
    }

    @PostMapping("/insertTwinEntityRelaData")
    @ApiOperation("插入孪生体实体关系数据")
    public Response insertTwinEntityRelaData(@RequestBody TwinEntityRelaDataInsertDto request) {
        return nebulaGraphOperationService.insertTwinEntityRelaData(request);
    }

    @PostMapping("/updateTwinEntityRelaData")
    @ApiOperation("更新孪生体实体关系中的关联属性")
    public Response updateTwinEntityRelaData(@RequestBody TwinEntityRelaDataUpdateDto request) {
        return nebulaGraphOperationService.updateTwinEntityRelaData(request);
    }

    @PostMapping("/deleteTwinEntityRelaData")
    @ApiOperation("删除孪生体实体关系数据")
    public Response deleteTwinEntityRelaData(@RequestBody TwinEntityRelaDataDeleteDto request) {
        return nebulaGraphOperationService.deleteTwinEntityRelaData(request);
    }

    @PostMapping("/getRelaEntityCode")
    @ApiOperation("根据一个实体code查询其直接相关联的实体信息")
    public Response getRelaEntityInfo(@RequestBody TwinEntityRelaDataQueryDto request) {
        return nebulaGraphOperationService.getRelaEntityInfo(request);
    }

}
