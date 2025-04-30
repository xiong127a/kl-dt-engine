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
@Schema(title = "解析文字入参", description = "解析文字入参")
public class GraphVertexAnalysisWord {

    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "查询关键字", required = true)
    private String word;
}
