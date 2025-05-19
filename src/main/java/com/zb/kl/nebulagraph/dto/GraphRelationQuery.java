package com.zb.kl.nebulagraph.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 根据一个点查询其关联的点信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(title = "根据一个点查询其关联的点信息", description = "根据一个点查询其关联的点信息")
public class GraphRelationQuery {

    @Schema(description = "空间名称", example = "movies", required = true)
    private String space;

    @Schema(description = "点", required = true)
    private String vid;

    @Schema(description = "边类型", required = true)
    private String edge;

}
