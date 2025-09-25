package com.zb.kl.nebulagraph.dto;

import cn.hutool.core.util.StrUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Builder
@Schema(title = "属性入参", description = "属性入参")
@Data
public class AttributeBean {

    /**
     * 属性名称
     **/
    @Schema(title = "tag/edge的属性名称", example = "p3", required = true)
    private String propertyName;
    /**
     * 属性类型 (int bool string double .........)
     **/
    @Schema(title = "索引长度:属性为string 必须有长度,其他类型不可传入 ", example = "30", required = true)
    private String indexLength;

    public String getPropertyName() {
        return "`"+propertyName +"`"+ getIndexLength();
    }

    private String getIndexLength() {
        if (StrUtil.isNotBlank(indexLength)) {
            return "(" + indexLength + ")";
        }
        return "";
    }

    private String getIndexFull() {
        if (StrUtil.isNotBlank(indexLength)) {
            return "(" + indexLength + ")";
        }
        return "";
    }
}
