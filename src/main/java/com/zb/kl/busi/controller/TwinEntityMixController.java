package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.TwinEntityMixService;
import com.zb.kl.entity.EntityEndMix;
import com.zb.kl.entity.EntityStartMix;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * @date 2024/12/25 17:04
 * @author chenghuikang
 * @version 1.0
 * @description 实体融合/拆分 控制器
 **/

@RequiredArgsConstructor
@Slf4j
@RestController
@RequestMapping("/entityMix")
public class TwinEntityMixController {
    private final TwinEntityMixService twinEntityMixService;

    @ApiOperation(value = "组织待融合实体", notes = "组织待融合实体")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "primaryEntityCode", value = "主实体编码", required = true),
            @ApiImplicitParam(name = "secondaryEntityCode", value = "副实体编码", required = true)
    })
    @GetMapping(value = "/buildWaitMixEntity")
    public Response<EntityStartMix> buildWaitMixEntity(String primaryEntityCode, String secondaryEntityCode) {
        try {
            log.info("Primary entity[primaryEntityCode={}] and secondary entity[secondaryEntityCode={}] to be fused.", primaryEntityCode, secondaryEntityCode);

            EntityStartMix result = twinEntityMixService.buildWaitMixEntity(primaryEntityCode, secondaryEntityCode);

            log.info("Construct the entity data results to be fused[result={}]", result);

            return Response.success(result);
        } catch (Exception e) {
            log.error("Failed to build the entity data to be fused.", e);

            return Response.failure(e.getMessage());
        }
    }

    @ApiOperation(value = "融合实体", notes = "融合实体")
    @PostMapping(value = "/mixEntity")
    public Response<Void> mixEntity(@RequestBody EntityEndMix entityEndMix) {
        try {
            log.info("Entity[{}] completed mix start...", entityEndMix);

            twinEntityMixService.mixEntity(entityEndMix);

            log.info("Entity completed mix end.");

            return Response.success();
        } catch (Exception e) {
            log.error("Failed to mix entity.", e);

            return Response.failure(e.getMessage());
        }
    }

    @ApiOperation(value = "拆分融合后的实体", notes = "拆分融合后的实体")
    @GetMapping(value = "/splitEntity")
    public Response<Void> splitEntity(String entityId) {
        try {
            log.info("Split Entity[entityCode={}] start...", entityId);

            twinEntityMixService.splitEntity(entityId);

            log.info("Split Entity completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("Failed to split entity.", e);

            return Response.failure(e.getMessage());
        }
    }

    @ApiOperation(value = "校验实体code是否已存在", notes = "校验实体code是否已存在")
    @PostMapping(value = "/verifyEntityCode")
    public Response<Boolean> verifyEntityCode(String entityCode) {
        try {
            log.info("VerifyEntityCode[{}] start...", entityCode);

            boolean result = twinEntityMixService.verifyEntityCode(entityCode);

            log.info("VerifyEntityCode completed[result={}].",result);

            return Response.success(result);
        } catch (Exception e) {
            log.error("Failed to mix entity.", e);

            return Response.failure(e.getMessage());
        }
    }
}
