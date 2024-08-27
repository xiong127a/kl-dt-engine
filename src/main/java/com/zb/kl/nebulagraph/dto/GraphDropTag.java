package com.zb.kl.nebulagraph.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ApiModel("删除tag入参")
public class GraphDropTag {

    /**
     * 空间名称
     **/
    @ApiModelProperty(value = "空间名称",example = "flceshi")
    private String space;

    @ApiModelProperty(value = "tag名称",example = "demo")
    private String tagName;

}
