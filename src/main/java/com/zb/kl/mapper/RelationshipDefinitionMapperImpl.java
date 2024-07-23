package com.zb.kl.mapper;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.zb.kl.kldtcommons.entity.DigitalTwinRelation;
import com.zb.kl.kldtskeleton.mapper.RelationshipDefinitionMapper2;

import java.util.List;
import java.util.Map;

/**
 * @date 2024/7/23 14:23
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class RelationshipDefinitionMapperImpl implements RelationshipDefinitionMapper2 {
    @Override
    public DigitalTwinRelation getRelationShipByRelationCode(String relationCode) {
        String sql = "select * from digital_twin_relation where code = '" + relationCode + "'";

        List<Map<String, Object>> list = JdbcTemplateUtil.getJdbcTemplate().queryForList(sql);

        if (CollUtil.isNotEmpty(list)){
            return BeanUtil.copyProperties(list.get(0),DigitalTwinRelation.class);
        }

        return null;
    }
}
