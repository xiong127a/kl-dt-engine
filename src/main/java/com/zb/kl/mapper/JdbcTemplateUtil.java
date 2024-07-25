package com.zb.kl.mapper;

import cn.hutool.core.convert.Convert;
import cn.hutool.setting.yaml.YamlUtil;
import com.mysql.cj.jdbc.MysqlDataSource;
import dm.jdbc.driver.DmdbDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Map;

/**
 * @date 2024/7/23 14:26
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class JdbcTemplateUtil {
    private static final String PROFILE;

    static {
        Map applicationMap = ((Map) YamlUtil.loadByPath("application.yml", Map.class).get("spring"));
        PROFILE = Convert.toStr(((Map) applicationMap.get("profiles")).get("active"));
    }

    private static JdbcTemplate jdbcTemplate;

    public static JdbcTemplate getJdbcTemplate() {
        log.warn("JdbcTemplateUtil active profile is [{}]",PROFILE);

        if (null != jdbcTemplate) {
            return jdbcTemplate;
        }

        DataSource dataSource;
        Map<String, Object> dataSourceConfig = getDataSourceConfig(String.format("application-%s.yml", PROFILE));
        String dmType = "dm";
        if (dmType.equals(PROFILE)) {
            // 设置达梦数据源
            DmdbDataSource dmDataSource = new DmdbDataSource();
            // 假设DataSourceImpl有相应的set方法来配置连接信息
            //jdbc:dm://192.168.4.120:5236/twin?rewriteBatchedStatements=true&useServerPrepStmts=false&allowMultiQueries=true
            dmDataSource.setURL(Convert.toStr(dataSourceConfig.get("url")));
            dmDataSource.setUser(Convert.toStr(dataSourceConfig.get("username")));
            dmDataSource.setPassword(Convert.toStr(dataSourceConfig.get("password")));
            // 其他达梦数据源特定的配置...
            dataSource = dmDataSource;
        } else {
            // 设置MySQL数据源
            MysqlDataSource mysqlDataSource = new MysqlDataSource();
            //jdbc:mysql://192.168.5.163:3306/kl_dt_models?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8
            mysqlDataSource.setURL(Convert.toStr(dataSourceConfig.get("url")));
            mysqlDataSource.setUser(Convert.toStr(dataSourceConfig.get("username")));
            mysqlDataSource.setPassword(Convert.toStr(dataSourceConfig.get("password")));
            mysqlDataSource.setDatabaseName("kl-dt-models");
            dataSource = mysqlDataSource;
        }

        jdbcTemplate = new JdbcTemplate(dataSource);

        return jdbcTemplate;
    }

    private static Map<String, Object> getDataSourceConfig(String profile) {
        Map<String, Object> springMap = (Map<String, Object>) YamlUtil.loadByPath(profile, Map.class).get("spring");
        Map<String, Object> datasourceMap = (Map<String, Object>) springMap.get("datasource");
        Map<String, Object> dynamicMap = (Map<String, Object>) datasourceMap.get("dynamic");
        Map<String, Object> datasourceSecondMap = (Map<String, Object>) dynamicMap.get("datasource");
        return (Map<String, Object>) datasourceSecondMap.get("master");
    }
}
