package com.zb.kl.nebulagraph.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 根据一个点查询其关联的点信息
 *
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ApiModel("根据一个点查询其关联的点信息")
public class GraphRelationQuery {

    @ApiModelProperty(value = "空间名称", example = "movies", required = true)
    private String space;

    @ApiModelProperty(value = "点", required = true)
    private String vid;

    @ApiModelProperty(value = "边类型", required = true)
    private String edge;

}
