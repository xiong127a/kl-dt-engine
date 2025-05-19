package com.zb.kl.nebulagraph.dto;

import io.swagger.v3.oas.annotations.media.Schema; // 确保导入正确的包
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(title = "查询索引入参") // 替换 @ApiModel 为 @Schema
public class GraphShowIndex extends PageBeanDto {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    /**
     * attribute:  tag/edge
     **/
    @Schema(description = "属性可选: tag/edge/fulltext", example = "tag", required = true)
    private String attribute;
}
