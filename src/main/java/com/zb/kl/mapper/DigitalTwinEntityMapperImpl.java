package com.zb.kl.mapper;

import cn.hutool.core.bean.BeanUtil;
import com.mysql.cj.jdbc.MysqlDataSource;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;


/**
 * @date 2024/3/5 17:55
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体实体持久化接口
 **/
public class DigitalTwinEntityMapperImpl implements DigitalTwinEntityMapper2 {
    private static final JdbcTemplate JDBC_TEMPLATE;

    static {
        JDBC_TEMPLATE = new JdbcTemplate();
        MysqlDataSource mysqlDataSource = new MysqlDataSource();
        mysqlDataSource.setURL("jdbc:mysql://192.168.5.163:3306/kl_dt_models?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8");
        mysqlDataSource.setUser("root");
        mysqlDataSource.setPassword("Jd2019");
        mysqlDataSource.setDatabaseName("kl-dt-models");
        JDBC_TEMPLATE.setDataSource(mysqlDataSource);
    }

    @Override
    public void save(DigitalTwinEntity digitalTwinEntity) {
        String sql = "insert into digital_twin_entity (id, entity_code, entity_name, twin_id, twin_code, twin_name, process_code, digital_system_entity_id, " +
                "digital_system_entity_column_name, twin_prop_name, capacity_center_code, generate_type, description) " +
                " value ('" + digitalTwinEntity.getId() + "',"
                + "'" + digitalTwinEntity.getEntityCode() + "',"
                + "'" + digitalTwinEntity.getEntityName() + "',"
                + "'" + digitalTwinEntity.getTwinId() + "',"
                + "'" + digitalTwinEntity.getTwinCode() + "',"
                + "'" + digitalTwinEntity.getTwinName() + "',"
                + "'" + digitalTwinEntity.getProcessCode() + "',"
                + "'" + digitalTwinEntity.getDigitalSystemEntityId() + "',"
                + "'" + digitalTwinEntity.getDigitalSystemEntityColumnName() + "',"
                + "'" + digitalTwinEntity.getTwinPropName() + "',"
                + "'" + digitalTwinEntity.getCapacityCenterCode() + "',"
                + "'" + digitalTwinEntity.getGenerateType() + "',"
                + "'" + digitalTwinEntity.getDescription() + "')";

        JDBC_TEMPLATE.execute(sql);
    }

    @Override
    public void update(DigitalTwinEntity digitalTwinEntity) {
        String sql = "update digital_twin_entity set entity_name = '" + digitalTwinEntity.getEntityName() + "', " +
                "description = '" + digitalTwinEntity.getDescription() + "' " +
                "where id = '" + digitalTwinEntity.getId() + "'";

        JDBC_TEMPLATE.execute(sql);
    }

    @Override
    public String getDigitalSystemEntityId(String digitalTwinEntityId) {
        String sql = "SELECT digital_system_entity_id FROM `digital_twin_entity` where `entity_code` = '" + digitalTwinEntityId + "'";

        List<String> entityDataIds = JDBC_TEMPLATE.queryForList(sql, String.class);

        if (entityDataIds.isEmpty()){
            return null;
        }

        return entityDataIds.get(0);
    }

    @Override
    public List<DigitalTwinEntity> listDigitalSystemEntitys() {
        String sql = "SELECT * FROM `digital_twin_entity`";

        List<Map<String, Object>> mapList = JDBC_TEMPLATE.queryForList(sql);
        return BeanUtil.copyToList(mapList, DigitalTwinEntity.class);
    }


}
