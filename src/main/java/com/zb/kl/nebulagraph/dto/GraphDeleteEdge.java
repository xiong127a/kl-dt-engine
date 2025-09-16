package com.zb.kl.nebulagraph.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(title = "删除边入参", description = "删除边入参")
public class GraphDeleteEdge {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "边类型edge名称", example = "e1", required = true)
    private String edgeName;

    @Schema(description = "点的起始VID", example = "11", required = true)
    private Object srcVid;

    @Schema(description = "点的目的VID", example = "12", required = true)
    private Object dstVid;

    @Schema(description = "关系权重,默认为0")
    private String rank;

}
