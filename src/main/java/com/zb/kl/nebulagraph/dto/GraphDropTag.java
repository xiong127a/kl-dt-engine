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
@Schema(title = "删除tag入参", description = "删除tag入参")
public class GraphDropTag {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi")
    private String space;

    @Schema(description = "tag名称", example = "demo")
    private String tagName;

}
