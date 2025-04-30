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
@Schema(title = "根据tag标签查询点入参实体") // 替换 @ApiModel 为 @Schema
public class GraphVertexTatsQuery extends PageBeanDto {

    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "标签", required = false)
    private String tag;

    @Schema(description = "点id", required = false)
    private Object pointKey;
}
