package com.zb.kl.busi.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 网关请求入参
 */
@Builder
@Data
@ApiModel(value = "网关请求入参", description = "网关请求入参")
public class RequestParamDto implements Serializable {

    @ApiModelProperty(value = "能力中心id/项目code", example = "12771259453344", required = true, position = 1)
    private Long abilityId;

    @ApiModelProperty(value = "流程id", example = "101", required = true, position = 1)
    private Long flowId;

    @ApiModelProperty(value = "数字线程code", example = "1154440541120", required = true, position = 1)
    private Long processCode;

    @ApiModelProperty(value = "孪生体id", example = "1001", required = true, position = 2)
    private String twinId;

    @ApiModelProperty(value = "端口号,有时填写", example = "8081", required = false, position = 3)
    private String port;

    @ApiModelProperty(value = "方法地址(类和方法路径,如test/query,GET时参数拼在后面)", example = "/digitalTwin/create", required = true, position = 4)
    private String method;

    @ApiModelProperty(value = "调用方式,POST、GET", example = "POST", required = true, position = 5)
    private String requestType;

    @ApiModelProperty(value = "POST时的入参,JSON字符串", example = "{\"flowId\":1,\"twinId\":\"DigitalTwin-2\"}", position = 6)
    private String params;

}
