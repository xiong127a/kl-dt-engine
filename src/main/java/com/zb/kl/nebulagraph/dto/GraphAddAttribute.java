package com.zb.kl.nebulagraph.dto;

import cn.hutool.core.util.ObjectUtil;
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
@Schema(title = "修改属性实体") // 替换 @ApiModel 为 @Schema
public class GraphAddAttribute {

    @Schema(description = "空间名称", example = "flceshi", required = true)
    private String space;

    @Schema(description = "attribute可选值: tag标签/edge边类型", example = "tag", required = true)
    private String attribute;

    @Schema(description = "属性名称", example = "t1", required = true)
    private String attributeName;

    @Schema(description = "tag/edge的属性名称", example = "p5")
    private String propertyName;

    @Schema(description = "属性类型,add 必传该类型 可选值: int bool string double .........", example = "string", required = false)
    private String propertyType;

    @Schema(description = "是否可为空: NOT NULL 或者 NULL", example = "NULL")
    private String isNull;

    @Schema(description = "默认值")
    private Object defaultValue;

    @Schema(description = "描述")
    private String common;

    public Object getDefaultValue() {
        if (!ObjectUtil.isNull(defaultValue)) {
            if (defaultValue instanceof String) {
                return "DEFAULT '" + defaultValue + "'";
            }
            return "DEFAULT " + defaultValue;
        }
        return defaultValue;
    }

    public String getCommon() {
        if (StrUtil.isNotBlank(common)) {
            return "COMMENT '" + common + "'";
        }
        return common;
    }
}
