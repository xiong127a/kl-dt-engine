package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.TwinEntityMixService;
import com.zb.kl.entity.EntityEndMix;
import com.zb.kl.entity.EntityStartMix;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

    @Operation(summary = "组织待融合实体", description = "组织待融合实体",
            parameters = {
                    @Parameter(name = "primaryEntityCode", description = "主实体编码", required = true, example = ""),
                    @Parameter(name = "secondaryEntityCode", description = "副实体编码", required = true, example = "")
            }
    )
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

    @Operation(summary = "融合实体", description = "融合实体")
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

    @Operation(summary = "拆分融合后的实体", description = "拆分融合后的实体")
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

    @Operation(summary = "校验实体code是否已存在", description = "校验实体code是否已存在")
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
