package com.zb.kl.nebulagraph.controller;


import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.*;
import com.zb.kl.kldtppp.entity.dto.nebula.*;
import com.zb.kl.service.graphdb.NebulaGraphOperationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

@RestController
@Tag(name = "Nubela控制器", description = "Nubela控制器")
@RequestMapping("/nebulaController")
public class NebulaGraphOperationController {

    @Resource
    NebulaGraphOperationService nebulaGraphOperationService;
    //能力中心code
    @Value("${nebula.abilityCenterCode}")
    private String abilityCenterCode;
    //能力中心名称
    @Value("${nebula.abilityCenterName}")
    private String abilityCenterName;

    @PostMapping("/createAbilityCenter")
    @Operation(summary = "创建能力中心")
    public Response createAbilityCenter(@RequestBody AbilityCenterCreateDto request) {
        request.setAbilityCode(abilityCenterCode);
        request.setAbilityName(abilityCenterName);
        return nebulaGraphOperationService.createAbilityCenter(request);
    }

    @PostMapping("/deleteAbilityCenter")
    @Operation(summary = "删除能力中心")
    public Response deleteAbilityCenter(@RequestBody AbilityCenterCreateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.deleteAbilityCenter(request);
    }

    @PostMapping("/createTwinEntity")
    @Operation(summary = "创建孪生体实体表")
    public Response createTwinEntity(@RequestBody TwinEntityCreateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.createTwinEntity(request);
    }

    @PostMapping("/deleteTwinEntity")
    @Operation(summary = "删除孪生体实体表")
    public Response deleteTwinEntity(@RequestBody TwinEntityCreateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.deleteTwinEntity(request);
    }

    @PostMapping("/insertTwinEntityData")
    @Operation(summary = "孪生体实体数据保存入参")
    public Response insertTwinEntityData(@RequestBody TwinEntityDataInsertUpdateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.insertTwinEntityData(request);
    }

    @PostMapping("/createTwinEntityRela")
    @Operation(summary = "创建孪生体实体关系表")
    public Response createTwinEntityRela(@RequestBody TwinEntityRelaCreateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.createTwinEntityRela(request);
    }

    @PostMapping("/insertTwinEntityRelaData")
    @Operation(summary = "插入孪生体实体关系数据")
    public Response insertTwinEntityRelaData(@RequestBody TwinEntityRelaDataInsertDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.insertTwinEntityRelaData(request);
    }

    @PostMapping("/updateTwinEntityRelaData")
    @Operation(summary = "更新孪生体实体关系中的关联属性")
    public Response updateTwinEntityRelaData(@RequestBody TwinEntityRelaDataUpdateDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.updateTwinEntityRelaData(request);
    }

    @PostMapping("/deleteTwinEntityRelaData")
    @Operation(summary = "删除孪生体实体关系数据")
    public Response deleteTwinEntityRelaData(@RequestBody TwinEntityRelaDataDeleteDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.deleteTwinEntityRelaData(request);
    }

    @PostMapping("/getRelaEntityCode")
    @Operation(summary = "根据一个实体code、一个孪生体关联code查询其所有关联的实体")
    public Response getRelaEntityInfo(@RequestBody TwinEntityRelaDataQueryDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.getRelaEntityInfo(request);
    }

    @PostMapping("/getRelaEntitys")
    @Operation(summary = "根据一个实体code、多个孪生体关联code查询其所有关联的实体")
    public Response getRelaEntitys(@RequestBody TwinEntityRelaDataQueryDto request) {
        request.setAbilityCode(abilityCenterCode);
        return nebulaGraphOperationService.getRelaEntitys(request);
    }

}
