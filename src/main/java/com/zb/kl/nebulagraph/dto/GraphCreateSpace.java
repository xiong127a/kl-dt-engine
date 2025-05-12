package com.zb.kl.nebulagraph.dto;

import cn.hutool.core.util.StrUtil;
import io.swagger.v3.oas.annotations.media.Schema; // 确保导入正确的包
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(title = "创建空间实体") // 替换 @ApiModel 为 @Schema
public class GraphCreateSpace {

    /**
     * 空间名称
     **/
    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    /**
     * 空间中文名称
     **/
    @Schema(description = "空间中文名称", example = "付琳测试", required = true)
    private String spaceChineseName;

    /**
     * 分片数量
     **/
    @Schema(description = "分片数量", example = "1")
    private Integer partitionNum;

    /**
     * 副本数量
     **/
    @Schema(description = "副本数量", example = "1")
    private Integer replicaFactor;

    /**
     * 类型
     **/
    @Schema(description = "点类型:INT64,FIXED_STRING", example = "INT64")
    private String fixedType = "INT64";

    /**
     * 类型大小
     **/
    @Schema(description = "类型长度,FIXED_STRING 此字段必填 如32,64")
    private String size = "";

    /**
     * 描述
     **/
    @Schema(description = "描述")
    private String comment;

    public String getSize() {
        if (StrUtil.isNotBlank(size)) {
            return "(" + size + ")";
        }
        return "";
    }
}
