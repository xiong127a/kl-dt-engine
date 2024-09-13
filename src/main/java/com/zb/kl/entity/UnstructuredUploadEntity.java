package com.zb.kl.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serial;
import java.io.Serializable;

/**
 * @date 2024/9/12 16:59
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@ApiModel("非结构化数据上传对象")
@Data
public class UnstructuredUploadEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = -451704064273172944L;

    @ApiModelProperty(value = "能力中心编码", example = "14396105435168")
    private Long abilityCode;

    @ApiModelProperty("孪生体编码")
    private String twinCode;

    @ApiModelProperty("实体编码")
    private String entityCode;

    @ApiModelProperty("属性名称")
    private String propertyCode;

    @ApiModelProperty("数字模型字段名")
    private String aspectPropCode;

    @ApiModelProperty("非结构化数据")
    private MultipartFile file;
}
