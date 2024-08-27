package com.zb.kl.nebulagraph.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

/**
 * 图可视化展示数据结构
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GraphData {
    private Collection<GraphNode> nodes;
    private Collection<GraphEdge> edges;
    private Collection<NodeType> NodeTypes;
}
