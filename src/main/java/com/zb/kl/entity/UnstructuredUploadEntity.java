package com.zb.kl.entity;

import io.swagger.v3.oas.annotations.media.Schema;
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

@Schema(title = "非结构化数据上传对象", description = "非结构化数据上传对象")
@Data
public class UnstructuredUploadEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = -451704064273172944L;

    @Schema(description = "能力中心编码", example = "14396105435168")
    private Long abilityCode;

    @Schema(description = "孪生体编码")
    private String twinCode;

    @Schema(description = "实体编码")
    private String entityCode;

    @Schema(description = "属性名称")
    private String propertyCode;

    @Schema(description = "数字模型字段名")
    private String aspectPropCode;

    @Schema(description = "非结构化数据")
    private MultipartFile file;
}
