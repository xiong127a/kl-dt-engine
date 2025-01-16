package com.zb.kl.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "树形节点对象",description = "树形节点对象")
public class Node {

    /**
     * 节点编码
     */
    @ApiModelProperty("树形菜单id")
    private String id;

    @ApiModelProperty("编码")
    private String code;
    /**
     * 节点名称
     */
    @ApiModelProperty("树形菜单名称")
    private String label;

    @ApiModelProperty("名称")
    private String name;


    @ApiModelProperty("顺序")
    private Integer orderNum;

    /**
     * 父节点编码
     */
    @ApiModelProperty("树形菜单的父id")
    private String parentNodeId;

    /**
     * 该点是否选中，默认不选中
     */
    @ApiModelProperty("是否选中")
    private Boolean checked = false;

    private Long updateTime;


    /**
     * 该点的子树集合
     */
    @ApiModelProperty("子菜单列表")
    private List<Node> children = new ArrayList<>();


}
