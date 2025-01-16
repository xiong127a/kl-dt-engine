package com.zb.kl.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.zb.kl.model.Node;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;


/**
 *
 * @description 构建树形菜单
 * @date 2024/1/29 17:30
 */
public class MenuUtils {
    private final List<Node> menuList;

    public MenuUtils(List<Node> menuList) {
        this.menuList = menuList;
    }

    /**
     * 建立树形结构
     *
     * @return
     */
    public List<Node> buildTree() {
        List<Node> treeMenus = new ArrayList<>();
        for (Node menuNode : getRootNode()) {
            menuNode = buildChileTree(menuNode);
            treeMenus.add(menuNode);
        }
        return treeMenus;
    }

    /**
     * 递归，建立子树形结构
     *
     * @param pNode 父节点
     * @return
     */
    public Node buildChileTree(Node pNode) {
        List<Node> chileMenus = new ArrayList<>();
        for (Node menuNode : menuList) {
            if (CharSequenceUtil.isEmpty(menuNode.getParentNodeId())) {
                continue;
            }
            if (menuNode.getParentNodeId().equals(pNode.getId())) {
                chileMenus.add(buildChileTree(menuNode));
            }
        }
        chileMenus.sort(Comparator.comparingLong(Node::getUpdateTime));
        pNode.setChildren(chileMenus);
        return pNode;
    }

    /**
     * 获取当前节点以及子节点
     *
     * @param id 节点或者父节点的id
     * @return
     */
    public Node getAllTreeNode(String id) {
        Node node = new Node();
        if (CharSequenceUtil.isNotBlank(id)) {
            if (!CollectionUtils.isEmpty(menuList)) {
                List<Node> firstList = menuList.stream().filter(v -> v.getId().equals(id)).collect(Collectors.toList());
                Node firstNode = new Node();
                if (!CollectionUtils.isEmpty(firstList)) {
                    firstNode = firstList.get(0);
                } else {
                    firstNode.setId(id);
                }
                node = buildChileTree(firstNode);
            }
        } else {
            Node newNode = Node.builder().id(id).label("").checked(false).build();
            node = buildChileTree(newNode);
        }
        return node;
    }

    /**
     * 获取当前节点以及子节点
     *
     * @param id           节点或者父节点的id
     * @param treeNodeList 节点的集合
     * @return
     */
    public Node getAllTreeNodes(String id, List<Node> treeNodeList) {
        Node node = new Node();
        if (CharSequenceUtil.isNotBlank(id)) {
            if (!CollectionUtils.isEmpty(treeNodeList)) {
                List<Node> firstList = treeNodeList.stream().filter(v -> v.getId().equals(id)).collect(Collectors.toList());
                Node firstNode = new Node();
                if (!CollectionUtils.isEmpty(firstList)) {
                    firstNode = firstList.get(0);
                } else {
                    firstNode.setId(id);
                }
                node = buildChileTree(firstNode);
            }
        } else {
            Node newNode = Node.builder().id(id).label("").checked(false).build();
            node = buildChileTree(newNode);
        }
        return node;
    }


    /**
     * 获取根节点(获取所有的父节点)
     *
     * @return
     */
    public List<Node> getRootNode() {
        List<Node> rootMenuLists = new ArrayList<>();
        for (Node menuNode : menuList) {
            if (CharSequenceUtil.isEmpty(menuNode.getParentNodeId()) || "0".equals(menuNode.getParentNodeId())) {
                rootMenuLists.add(menuNode);
            }
        }
        return rootMenuLists;
    }
}

