package com.zb.kl.mapper;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.mysql.cj.jdbc.MysqlDataSource;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
import dm.jdbc.driver.DmdbDataSource;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;


/**
 * @date 2024/3/5 17:55
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体实体持久化接口
 **/
@Component
public class DigitalTwinEntityMapperImpl implements DigitalTwinEntityMapper2 {
    private static final JdbcTemplate JDBC_TEMPLATE;
    /**
     * 记得根据不同数据库修改下面配置
     */
    private static final String DBTYPE = "mysql";

    static {
        DataSource dataSource = null;
        if ("mysql".equalsIgnoreCase(DBTYPE)) {
            // 设置MySQL数据源
            MysqlDataSource mysqlDataSource = new MysqlDataSource();
            mysqlDataSource.setURL("jdbc:mysql://192.168.5.163:3306/kl_dt_models?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8");
            mysqlDataSource.setUser("root");
            mysqlDataSource.setPassword("Jd2019");
            mysqlDataSource.setDatabaseName("kl-dt-models");// 注意：其他属性如useSSL等根据实际情况调整
            dataSource = mysqlDataSource;
        } else if ("dm".equalsIgnoreCase(DBTYPE)) {
            // 设置达梦数据源
            DmdbDataSource dmDataSource = new DmdbDataSource();
            // 假设DataSourceImpl有相应的set方法来配置连接信息
            dmDataSource.setURL("jdbc:dm://192.168.4.120:5236/twin?rewriteBatchedStatements=true&useServerPrepStmts=false&allowMultiQueries=true");
            dmDataSource.setUser("MODEL");
            dmDataSource.setPassword("MODEL");
            // 其他达梦数据源特定的配置...
            dataSource = dmDataSource;
        }

        JDBC_TEMPLATE = new JdbcTemplate(dataSource);
    }

    @Override
    public void save(DigitalTwinEntity digitalTwinEntity) {
        String sql = "insert into digital_twin_entity (id, entity_code, entity_name, twin_id, twin_code, twin_name, process_code, digital_system_entity_id, " +
                "digital_system_entity_column_name, twin_prop_name, capacity_center_code, generate_type, description) " +
                " values ('" + digitalTwinEntity.getId() + "',"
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
        String sql = "SELECT digital_system_entity_id FROM digital_twin_entity where entity_code = '" + digitalTwinEntityId + "'";

        List<String> entityDataIds = JDBC_TEMPLATE.queryForList(sql, String.class);

        if (entityDataIds.isEmpty()) {
            return null;
        }

        return entityDataIds.get(0);
    }

    @Override
    public DigitalTwinEntity queryEntityByCode(String entityCode) {
        String sql = "SELECT * FROM digital_twin_entity where entity_code = '" + entityCode + "'";

        List<DigitalTwinEntity> digitalTwinEntities;
        if (DBTYPE.equals("dm")) {
            digitalTwinEntities = JDBC_TEMPLATE.query(sql, new BeanPropertyRowMapper<>(DigitalTwinEntity.class));
        } else {
            digitalTwinEntities = JDBC_TEMPLATE.queryForList(sql, DigitalTwinEntity.class);
        }

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            return digitalTwinEntities.get(0);
        }

        return null;
    }

    @Override
    public List<DigitalTwinEntity> listDigitalSystemEntitys() {
        String sql = "SELECT * FROM digital_twin_entity";

        List<Map<String, Object>> mapList = JDBC_TEMPLATE.queryForList(sql);
        return BeanUtil.copyToList(mapList, DigitalTwinEntity.class);
    }


}
