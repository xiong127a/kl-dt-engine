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
@Schema(title = "创建点入参", description = "创建点入参")
public class GraphCreateVertex {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "标签tag名称", example = "t1", required = true)
    private String tagName;

    @Schema(description = "标签tag属性集合", required = false)
    private List<String> tagList;

    /**
     * point的key
     **/
    @Schema(description = "点的VID", required = true)
    private Object pointKey;

    @Schema(description = "标签tag的属性值集合", required = false)
    private List<Object> tagValueList;
}
