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

    @Schema(description = "本体code")
    private String twinCode;
    @Schema(description = "实体code")
    private String entityCode;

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

    private KnowledgeBaseData knowledgeBaseData;

    @Getter
    @Setter
    public static class KnowledgeBaseData {
        @Schema(description = "索引方式 (high_quality:高质量<向量>; economy:经济<关键字>); 索引方式为\"经济\"时检索方式是\"倒排索引\", 实际用的也是\"全文检索\";")
        private String indexingTechnique;

        @Schema(description = "总大小")
        private Integer size = 0;

        @Schema(description = "文件数量")
        private Integer fileNum = 0;
    }
}
