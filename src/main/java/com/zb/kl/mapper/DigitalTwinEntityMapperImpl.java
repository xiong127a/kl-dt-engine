package com.zb.kl.mapper;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper2;
import org.springframework.jdbc.core.BeanPropertyRowMapper;

import java.util.List;
import java.util.Map;


/**
 * @date 2024/3/5 17:55
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体实体持久化接口
 **/
public class DigitalTwinEntityMapperImpl implements DigitalTwinEntityMapper2 {
    @Override
    public void save(DigitalTwinEntity digitalTwinEntity) {
        String sql = "insert into digital_twin_entity (id, entity_code, entity_name, twin_id, twin_code, twin_name, process_code, entity_data_id, " +
                "entity_data_column_name, twin_prop_name, ability_code, generate_type, description) " +
                " values ('" + digitalTwinEntity.getId() + "',"
                + "'" + digitalTwinEntity.getEntityCode() + "',"
                + "'" + digitalTwinEntity.getEntityName() + "',"
                + "'" + digitalTwinEntity.getTwinId() + "',"
                + "'" + digitalTwinEntity.getTwinCode() + "',"
                + "'" + digitalTwinEntity.getTwinName() + "',"
                + "'" + digitalTwinEntity.getProcessCode() + "',"
                + "'" + digitalTwinEntity.getEntityDataId() + "',"
                + "'" + digitalTwinEntity.getEntityDataColumnName() + "',"
                + "'" + digitalTwinEntity.getTwinPropName() + "',"
                + "'" + digitalTwinEntity.getAbilityCode() + "',"
                + "'" + digitalTwinEntity.getGenerateType() + "',"
                + "'" + digitalTwinEntity.getDescription() + "')";

        JdbcTemplateUtil.getJdbcTemplate().execute(sql);
    }

    @Override
    public void update(DigitalTwinEntity digitalTwinEntity) {
        String sql = "update digital_twin_entity set entity_name = '" + digitalTwinEntity.getEntityName() + "', " +
                "description = '" + digitalTwinEntity.getDescription() + "' " +
                "where id = '" + digitalTwinEntity.getId() + "'";

        JdbcTemplateUtil.getJdbcTemplate().execute(sql);
    }

    @Override
    public String getDigitalSystemEntityId(String digitalTwinEntityId) {
        String sql = "SELECT entity_data_id FROM digital_twin_entity where entity_code = '" + digitalTwinEntityId + "'";

        List<String> entityDataIds = JdbcTemplateUtil.getJdbcTemplate().queryForList(sql, String.class);

        if (entityDataIds.isEmpty()) {
            return null;
        }

        return entityDataIds.get(0);
    }

    @Override
    public DigitalTwinEntity queryEntityByCode(String entityCode) {
        String sql = "SELECT * FROM digital_twin_entity where entity_code = '" + entityCode + "'";

        List<DigitalTwinEntity> digitalTwinEntities = JdbcTemplateUtil.getJdbcTemplate().query(sql, new BeanPropertyRowMapper<>(DigitalTwinEntity.class));

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            return digitalTwinEntities.get(0);
        }

        return null;
    }

    @Override
    public List<DigitalTwinEntity> listDigitalSystemEntitys() {
        String sql = "SELECT * FROM digital_twin_entity";

        List<Map<String, Object>> mapList = JdbcTemplateUtil.getJdbcTemplate().queryForList(sql);
        return BeanUtil.copyToList(mapList, DigitalTwinEntity.class);
    }


}
