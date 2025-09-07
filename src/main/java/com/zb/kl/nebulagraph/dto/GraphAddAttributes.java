package com.zb.kl.nebulagraph.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(title = "修改多个属性实体") // 替换 @ApiModel 为 @Schema
public class GraphAddAttributes {

    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "attribute可选值: tag标签/edge边类型", example = "tag", required = true)
    private String attribute;

    @Schema(description = "属性名称", example = "t1", required = true)
    private String attributeName;

    @Schema(description = "属性列表", example = "t1", required = true)
    List<PropertyBean> propertyList;

}
