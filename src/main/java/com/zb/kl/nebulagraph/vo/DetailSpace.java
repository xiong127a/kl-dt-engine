package com.zb.kl.nebulagraph.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(title = "图空间详情实体", description = "图空间详情实体")
@Data
public class DetailSpace {

    @Schema(description = "空间名称")
    private String space;

    @Schema(description = "标签个数")
    private Integer tagsNum;

    @Schema(description = "边类型个数")
    private Integer edgesNum;

    //@Schema(description = "空间备注")
    //private String spaceComment;

}
