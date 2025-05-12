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
@Schema(title = "通用入参实体") // 替换 @ApiModel 为 @Schema
public class GraphSpace extends PageBeanDto {

    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;
}
