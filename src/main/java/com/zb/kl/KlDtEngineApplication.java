package com.zb.kl;


import com.zb.kl.kldtskeleton.eventrouting.EventRouter;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

/**
 * @author lenovo
 */
@MapperScan(basePackages = {"com.zb.kl.mapper","com.zb.kl.kldtskeleton.mapper"})
@SpringBootApplication
@EnableSwagger2
@EnableScheduling
public class KlDtEngineApplication {

    public static void main(String[] args) throws Exception {
        SpringApplication.run(KlDtEngineApplication.class, args);

        EventRouter.getInstance().initialize();

        /*TODO：Need revmove when refactor*/
        ResourceManager.getInstance().initializeAllEntities();


//        DataSourceConf conf = new DataSourceConf();
//        conf.setUrl("jdbc:ignite:thin://192.168.6.104/BUILDER");
//        conf.setDriverClassName("org.apache.ignite.IgniteJdbcThinDriver");
//        conf.setLogSql(true);
//        JDBCBootstrap.start(conf);
//
//        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?";
//        Map<String, Object> map = KLJdbc.queryForMap(KLJdbc.currentUse(), sql, "BUILDER","DIGITAL_TWIN_ENTITY");
//        System.out.println(map);
//        System.out.println(map.get("COUNT(*)"));

        System.out.println("KlDtEngineApplication启动成功！");
    }

}
