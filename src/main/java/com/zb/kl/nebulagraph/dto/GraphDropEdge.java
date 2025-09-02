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
@Schema(title = "删除edge入参", description = "删除edge入参")
public class GraphDropEdge {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi")
    private String space;

    @Schema(description = "edge名称", example = "demo")
    private String edgeName;

}
