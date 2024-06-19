package com.zb.kl.mapper;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.setting.yaml.YamlUtil;
import com.mysql.cj.jdbc.MysqlDataSource;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
import dm.jdbc.driver.DmdbDataSource;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;


/**
 * @date 2024/3/5 17:55
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体实体持久化接口
 **/
public class DigitalTwinEntityMapperImpl implements DigitalTwinEntityMapper2 {
    private static final String PROFILE;

    static {
        Map applicationMap = ((Map) YamlUtil.loadByPath("application.yml", Map.class).get("spring"));
        PROFILE = Convert.toStr(((Map) applicationMap.get("profiles")).get("active"));
    }

    private final String mysqlType = "dev";

    private JdbcTemplate jdbcTemplate;

    private void checkAndInitJdbcTemplate() {

        if (null == jdbcTemplate) {
            DataSource dataSource;
            Map<String, Object> dataSourceConfig;

            if (mysqlType.equals(PROFILE)) {
                dataSourceConfig = getDataSourceConfig("application-dev.yml");

                // 设置MySQL数据源
                MysqlDataSource mysqlDataSource = new MysqlDataSource();
                //jdbc:mysql://192.168.5.163:3306/kl_dt_models?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8
                mysqlDataSource.setURL(Convert.toStr(dataSourceConfig.get("url")));
                mysqlDataSource.setUser(Convert.toStr(dataSourceConfig.get("username")));
                mysqlDataSource.setPassword(Convert.toStr(dataSourceConfig.get("password")));
                mysqlDataSource.setDatabaseName("kl-dt-models");
                dataSource = mysqlDataSource;
            } else {
                dataSourceConfig = getDataSourceConfig("application-dm.yml");

                // 设置达梦数据源
                DmdbDataSource dmDataSource = new DmdbDataSource();
                // 假设DataSourceImpl有相应的set方法来配置连接信息
                //jdbc:dm://192.168.4.120:5236/twin?rewriteBatchedStatements=true&useServerPrepStmts=false&allowMultiQueries=true
                dmDataSource.setURL(Convert.toStr(dataSourceConfig.get("url")));
                dmDataSource.setUser(Convert.toStr(dataSourceConfig.get("username")));
                dmDataSource.setPassword(Convert.toStr(dataSourceConfig.get("password")));
                // 其他达梦数据源特定的配置...
                dataSource = dmDataSource;
            }

            jdbcTemplate = new JdbcTemplate(dataSource);
        }
    }

    private Map<String, Object> getDataSourceConfig(String profile) {
        Map<String, Object> springMap = (Map<String, Object>) YamlUtil.loadByPath(profile, Map.class).get("spring");
        Map<String, Object> datasourceMap = (Map<String, Object>) springMap.get("datasource");
        Map<String, Object> dynamicMap = (Map<String, Object>) datasourceMap.get("dynamic");
        Map<String, Object> datasourceSecondMap = (Map<String, Object>) dynamicMap.get("datasource");
        return (Map<String, Object>) datasourceSecondMap.get("master");
    }

    @Override
    public void save(DigitalTwinEntity digitalTwinEntity) {
        checkAndInitJdbcTemplate();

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

        jdbcTemplate.execute(sql);
    }

    @Override
    public void update(DigitalTwinEntity digitalTwinEntity) {
        checkAndInitJdbcTemplate();

        String sql = "update digital_twin_entity set entity_name = '" + digitalTwinEntity.getEntityName() + "', " +
                "description = '" + digitalTwinEntity.getDescription() + "' " +
                "where id = '" + digitalTwinEntity.getId() + "'";

        jdbcTemplate.execute(sql);
    }

    @Override
    public String getDigitalSystemEntityId(String digitalTwinEntityId) {
        checkAndInitJdbcTemplate();

        String sql = "SELECT digital_system_entity_id FROM digital_twin_entity where entity_code = '" + digitalTwinEntityId + "'";

        List<String> entityDataIds = jdbcTemplate.queryForList(sql, String.class);

        if (entityDataIds.isEmpty()) {
            return null;
        }

        return entityDataIds.get(0);
    }

    @Override
    public DigitalTwinEntity queryEntityByCode(String entityCode) {
        checkAndInitJdbcTemplate();

        String sql = "SELECT * FROM digital_twin_entity where entity_code = '" + entityCode + "'";

        List<DigitalTwinEntity> digitalTwinEntities;

        if (!mysqlType.equals(PROFILE)) {
            digitalTwinEntities = jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(DigitalTwinEntity.class));
        } else {
            digitalTwinEntities = jdbcTemplate.queryForList(sql, DigitalTwinEntity.class);
        }

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            return digitalTwinEntities.get(0);
        }

        return null;
    }

    @Override
    public List<DigitalTwinEntity> listDigitalSystemEntitys() {
        checkAndInitJdbcTemplate();

        String sql = "SELECT * FROM digital_twin_entity";

        List<Map<String, Object>> mapList = jdbcTemplate.queryForList(sql);
        return BeanUtil.copyToList(mapList, DigitalTwinEntity.class);
    }


}
