package com.zb.kl.config;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.zb.kl.exception.CommonException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.sql.DataSource;
import java.io.File;
import java.sql.SQLException;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-22
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "job-admin", name = "enable", matchIfMissing = false)
@AutoConfigureAfter(DataSource.class)
public class SQLiteInitConfig {

    @Value("${spring.sqlite.filePath:D:\\data}")
    private String filePath;
    @Value("${spring.sqlite.dbName:sqlite_job.db}")
    private String dbName;
    private static final String JOB_SCHEMA = "classpath:sqlite/schema_job.sql";
    private static final String JOB_DATA = "classpath:sqlite/data_job.sql";
    private static final String JOB_SELECT = "classpath:sqlite/select_job.sql";

    @Resource
    private ApplicationContextRegister applicationContextRegister;
    @Resource
    private DataSource dataSource;

    @PostConstruct
    public void init() {
        String path = filePath + File.separator + dbName;
        File f = new File(path);
        long totalSpace = 0;
        if (f.exists()) {
            totalSpace = FileUtil.size(f);
        } else {
            FileUtil.touch(path);
        }
        log.info(path + " 总大小: " + f.getTotalSpace());
        if (totalSpace == 0 || totalSpace == 4 * 1024) {
            log.info(">>> SQLite初始化开始");
            try {
                testConnect();
            } catch (ScriptException e) {
                log.info(">>> ScriptException.");
                try {
                    log.info(">>> SQLite初始化库表结构...");
                    initSchema();
                    log.info(">>> SQLite初始化库表数据...");
                    initData();
                    log.info(">>> SQLite初始化库表完成！");
                } catch (SQLException ex) {
                    log.error(">>> SQLException. {}", e.getMessage());
                    throw new CommonException("数据源异常！");
                }
            } catch (SQLException e) {
                log.error(">>> SQLException. 2 {}", e.getMessage());
                throw new CommonException("数据源异常！");
            }
            log.info(">>> SQLite初始化结束!!!");
        }
    }

    private void initSchema() throws SQLException, ScriptException {
        org.springframework.core.io.Resource schemaSql = applicationContextRegister.getResource(JOB_SCHEMA);
        ScriptUtils.executeSqlScript(dataSource.getConnection(), schemaSql);
    }

    private void initData() throws SQLException, ScriptException {
        org.springframework.core.io.Resource dataSql = applicationContextRegister.getResource(JOB_DATA);
        ScriptUtils.executeSqlScript(dataSource.getConnection(), dataSql);
    }

    private void testConnect() throws SQLException, ScriptException {
        org.springframework.core.io.Resource schemaSql = applicationContextRegister.getResource(JOB_SELECT);
        ScriptUtils.executeSqlScript(dataSource.getConnection(), schemaSql);
    }
}
