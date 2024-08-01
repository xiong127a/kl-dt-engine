package com.zb.kl.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 孪生体实体-对象
 * </p>
 *
 * @author guoxinchao
 * @since 2024-01-26 16:57:49
 */
@Data
@ApiModel(value = "孪生体实体查询对象", description = "孪生体实体查询对象")
public class TwinEntityQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 6290261401371767659L;

    @ApiModelProperty("孪生体实体名称")
    private String name;

    @ApiModelProperty("能力中心Code")
    private String abilityCode;

    @ApiModelProperty("孪生体id")
    private String twinId;

    @ApiModelProperty("编排孪生体id")
    private String arrangeTwinId;

    @ApiModelProperty("当前页数")
    private Long pageNo;

    @ApiModelProperty("每页显示条数")
    private Long pageSize;
}