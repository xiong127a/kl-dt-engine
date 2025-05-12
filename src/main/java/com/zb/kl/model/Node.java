package com.zb.kl.model;

import io.swagger.v3.oas.annotations.media.Schema; // 确保导入正确的包
import lombok.*;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Accessors(chain = true)
@Schema(title = "树形节点对象", description = "树形节点对象") // 替换 @ApiModel 为 @Schema
public class Node {

    /**
     * 节点编码
     */
    @Schema(description = "树形菜单id")
    private String id;

    @Schema(description = "编码")
    private String code;

    /**
     * 节点名称
     */
    @Schema(description = "树形菜单名称")
    private String label;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "顺序")
    private Integer orderNum;

    /**
     * 父节点编码
     */
    @Schema(description = "树形菜单的父id")
    private String parentNodeId;

    /**
     * 该点是否选中，默认不选中
     */
    @Schema(description = "是否选中")
    private Boolean checked = false;

    private Long updateTime;

    /**
     * 该点的子树集合
     */
    @Schema(description = "子菜单列表")
    private List<Node> children = new ArrayList<>();
}
