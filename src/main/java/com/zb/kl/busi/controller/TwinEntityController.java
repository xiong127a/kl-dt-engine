package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @ApiImplicitParam(name = "id", value = "实体id", example = "")
    @ApiOperation(value = "根据实体id删除实体", notes = "根据实体id删除实体")
    @GetMapping(value = "/deleteById")
    public Response<Void> deleteById(@RequestParam("id") String id) {
        log.info("Twin entity deleteById id : [{}]", id);

        entityService.deleteById(id);

        log.info("Twin entity deleteById completed.");

        return Response.success();
    }
}
