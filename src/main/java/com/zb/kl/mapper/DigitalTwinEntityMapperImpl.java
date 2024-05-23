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
    private static final JdbcTemplate jdbcTemplate;

    static {
        jdbcTemplate = new JdbcTemplate();
        MysqlDataSource mysqlDataSource = new MysqlDataSource();
        mysqlDataSource.setURL("jdbc:mysql://192.168.5.163:3306/kl_dt_models?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8");
        mysqlDataSource.setUser("root");
        mysqlDataSource.setPassword("Jd2019");
        mysqlDataSource.setDatabaseName("kl-dt-models");
        jdbcTemplate.setDataSource(mysqlDataSource);
    }

    @Override
    public void save(DigitalTwinEntity digitalTwinEntity) {
        String sql = "insert into digital_twin_entity (digital_twin_id, digital_twin_name, digital_twin_entity_id, digital_twin_entity_name, digital_twin_entity_show_name, capacity_center_id, digital_system_entity_id, digital_system_entity_column_name, digital_twin_prop_name, process_code) " +
                " value ('" + digitalTwinEntity.getDigitalTwinId() + "',"
                + "'" + digitalTwinEntity.getDigitalTwinName() + "',"
                + "'" + digitalTwinEntity.getDigitalTwinEntityId() + "',"
                + "'" + digitalTwinEntity.getDigitalTwinEntityName() + "',"
                + "'" + digitalTwinEntity.getDigitalTwinEntityShowName() + "',"
                + "'" + digitalTwinEntity.getCapacityCenterId() + "',"
                + "'" + digitalTwinEntity.getDigitalSystemEntityId() + "',"
                + "'" + digitalTwinEntity.getDigitalSystemEntityColumnName() + "',"
                + "'" + digitalTwinEntity.getDigitalTwinPropName() + "',"
                + "'" + digitalTwinEntity.getProcessCode() + "')";

        jdbcTemplate.execute(sql);
    }

    @Override
    public void update(DigitalTwinEntity digitalTwinEntity) {
        String sql = "update digital_twin_entity set where ";
    }

    @Override
    public String getDigitalSystemEntityId(String digitalTwinEntityId) {
        String sql = "SELECT digital_system_entity_id FROM `digital_twin_entity` where digital_twin_entity_id = '" + digitalTwinEntityId + "'";

        return jdbcTemplate.queryForObject(sql,String.class);
    }

    @Override
    public List<DigitalTwinEntity> listDigitalSystemEntityIds() {
        String sql = "SELECT * FROM `digital_twin_entity`";

        List<Map<String, Object>> mapList = jdbcTemplate.queryForList(sql);
        return BeanUtil.copyToList(mapList, DigitalTwinEntity.class);
    }


}
