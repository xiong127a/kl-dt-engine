package com.zb.kl.busi.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * @date 2024/5/8 17:35
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@ApiModel("执行服务时前端dto对象")
@Data
public class ServiceExecuteDto implements Serializable {
    @ApiModelProperty(value = "孪生体名称", example = "ck_0508_01")
    private String twinName;

    @ApiModelProperty(value = "服务名称", example = "getAspectValues")
    private String serviceName;

    @ApiModelProperty(value = "执行引擎执行服务需要参数")
    private Map<String, Object> engineParams;

    @ApiModelProperty(value = "孪生体id", example = "2f180a0512ab4eee8791a7255ad9977d_12771259453344")
    private String twinId;

    @ApiModelProperty(value = "能力中心id", example = "12771259453344")
    private Long abilityId;

    @ApiModelProperty(value = "孪生体实体id", example = "g")
    private String entityId;
}
