package com.zb.kl.busi.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.FullTwinDefinitionService;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.entity.FullTwinDefinition;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * @date 2024/7/30 17:52
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Slf4j
@RequestMapping("/twinDefinition")
@RestController
public class TwinDefinitionController {
    private final FullTwinDefinitionService definitionService;

    private final ObjectMapper objectMapper;

    @ApiImplicitParam(name = "fullTwinDefinition")
    @PostMapping("/save")
    public Response<Void> save(@RequestBody FullTwinDefinition fullTwinDefinition) throws JsonProcessingException {
        log.info("Twin full definition info save FullTwinDefinition [{}]", objectMapper.writeValueAsString(fullTwinDefinition));

        definitionService.save(fullTwinDefinition);

        log.info("Twin full definition info save successful");

        return Response.success();
    }

    @ApiImplicitParams({
            @ApiImplicitParam(name = "twinId", value = "孪生体id", required = true, dataTypeClass = String.class, example = "c08d73b667634b02a532d4d0d1ca31c5_14396105435168"),
            @ApiImplicitParam(name = "type", value = "孪生体id", required = true, dataTypeClass = Integer.class, example = "0")
    })
    @PostMapping("/removeByTwinIdAndType")
    public Response<Void> removeByTwinIdAndType(@RequestParam("twinId") String twinId, @RequestParam("type") Integer type) {
        log.info("Twin full definition info removeByTwinIdAndType twinId : [{}] type : [{}]", twinId, type);

        definitionService.removeByTwinIdAndType(twinId, type);

        log.info("Twin full definition info removeByTwinIdAndType successful");

        return Response.success();
    }

    @ApiImplicitParams({
            @ApiImplicitParam(name = "twinId", value = "孪生体id", required = true, dataTypeClass = String.class, example = "c08d73b667634b02a532d4d0d1ca31c5_14396105435168"),
            @ApiImplicitParam(name = "type", value = "孪生体id", required = true, dataTypeClass = Integer.class, example = "0")
    })
    @PostMapping("/selectByTwinIdAndType")
    public Response<FullTwinDefinition> selectByTwinIdAndType(@RequestParam("twinId") String twinId, @RequestParam("type") Integer type) throws JsonProcessingException {
        log.info("Twin full definition info selectByTwinIdAndType twinId : [{}] type : [{}]", twinId, type);

        FullTwinDefinition definition = definitionService.selectByTwinIdAndType(twinId, type);

        log.info("Twin full definition info selectByTwinIdAndType result : [{}]", objectMapper.writeValueAsString(definition));

        return Response.success(definition);
    }
}
