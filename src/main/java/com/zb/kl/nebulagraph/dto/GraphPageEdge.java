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
@Schema(title = "查询边分页入参") // 替换 @ApiModel 为 @Schema
public class GraphPageEdge extends PageBeanDto {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "边类型edge", required = false)
    private String edge;

    @Schema(description = "起点或者终点ID", required = false)
    private String vid;
}
