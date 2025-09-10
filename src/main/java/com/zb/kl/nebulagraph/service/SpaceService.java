package com.zb.kl.nebulagraph.service;

import cn.hutool.core.collection.CollectionUtil;
import com.zb.kl.nebulagraph.constant.AttributeEnum;
import com.zb.kl.nebulagraph.dto.GraphCreateSpace;
import com.zb.kl.nebulagraph.dto.GraphShowAttribute;
import com.zb.kl.nebulagraph.dto.GraphShowInfo;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.AttributeVo;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.CommonVo;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.DetailSpace;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Descriptin: 图空间
 * @ClassName: SpaceService
 */
@Service
public class SpaceService {

    @Autowired
    GraphCommonService graphCommonService;

    public List<CommonVo> createSpace(GraphCreateSpace graphCreateSpace) {
        List list = graphCommonService.executeJson(NebulaUtil.createSpace(graphCreateSpace), CommonVo.class);
        return list;
    }

    /**
     * 删除图空间
     * @param graphCreateSpace
     * @return
     */
    public List<CommonVo> dropSpace(GraphCreateSpace graphCreateSpace) {
        List list = graphCommonService.executeJson(NebulaUtil.dropSpace(graphCreateSpace), CommonVo.class);
        return list;
    }

    public List<DetailSpace> detailSpace(GraphShowAttribute graphShowAttribute) {

        // 所有图空间
        List<AttributeVo> spacesList = graphCommonService.executeJson(NebulaUtil.showAttributes(graphShowAttribute), AttributeVo.class);
        AttributeVo attributeVo1 = spacesList.get(0);

        List<DetailSpace> detailSpaceList = CollectionUtil.newArrayList();

        DetailSpace detailSpace = null;
        for (AttributeVo.DataBean datum : attributeVo1.getData()) {
            int tagsNum = 0;
            int edgesNum = 0;
            int tag = 0;
            detailSpace = new DetailSpace();
            // 查询tgas/edges
            String spaceName = datum.getRow().get(0);
            graphShowAttribute.setSpace(spaceName);
            graphShowAttribute.setAttribute(AttributeEnum.TAGS.name());
            List<AttributeVo> tagsList = graphCommonService.executeJson(NebulaUtil.showAttributes(graphShowAttribute), AttributeVo.class);

            AttributeVo attributeVoTag = tagsList.get(0);
            for (AttributeVo.DataBean attributeVoTagDatum : attributeVoTag.getData()) {
                tagsNum += attributeVoTagDatum.getRow().size();
            }
            graphShowAttribute.setAttribute(AttributeEnum.EDGES.name());
            List<AttributeVo> edgesList = graphCommonService.executeJson(NebulaUtil.showAttributes(graphShowAttribute), AttributeVo.class);
            for (AttributeVo.DataBean dataBean : edgesList.get(0).getData()) {
                edgesNum += dataBean.getRow().size();
            }
            detailSpace.setSpace(spaceName);
            detailSpace.setTagsNum(tagsNum);
            detailSpace.setEdgesNum(edgesNum);
            detailSpaceList.add(detailSpace);
        }

        return detailSpaceList;
    }

    public List<AttributeVo> spaceInfo(String space) {
        return graphCommonService.executeJson(NebulaUtil.showAttributeInfo(GraphShowInfo.builder()
                .attribute("space").attributeName(space).space(space).build()), AttributeVo.class);
    }

}
