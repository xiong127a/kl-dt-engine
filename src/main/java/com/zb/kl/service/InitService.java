package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import com.google.common.base.Stopwatch;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.jdbckl.DataSourceConf;
import com.zb.kl.kldtcommons.jdbckl.JDBCBootstrap;
import com.zb.kl.kldtcommons.jdbckl.KLJdbc;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtskeleton.managers.DigitalEntitiesManager;

import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 初始化方法
 **/
@DependsOn({"springContextUtil", "igniteCacheUtil2", "internalTwinningManager"})
@Slf4j
@Service
public class InitService {
    @Resource
    private DigitalTwinService digitalTwinService;
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private IgniteCacheAble igniteCacheAble;
    @Resource
    private DigitalTwinEntityMapper entityMapper;

    /**
     * 驱动
     */
    @Value("${zb.datasource.igniteBuilder.driverClassName}")
    private String driverClassName;
    /**
     * 连接串
     */
    @Value("${zb.datasource.igniteBuilder.url}")
    private String url;
    /**
     * 用户名
     */
    @Value("${zb.datasource.igniteBuilder.username}")
    private String username;
    /**
     * 密码
     */
    @Value("${zb.datasource.igniteBuilder.password}")
    private String password;
    /**
     * 打印sql
     */
    @Value("${zb.datasource.logSql}")
    private boolean logSql = false;

    /**
     * 初始化配置
     */
    @PostConstruct
    public void initSettings() {
        //this.delGatewayTwinRela();

        //this.recoverDigitalTwinEntityIds();
        DataSourceConf conf = new DataSourceConf();
        conf.setDriverClassName(driverClassName);
        conf.setUrl(url);
        conf.setUsername(username);
        conf.setPassword(password);
        conf.setLogSql(logSql);
        JDBCBootstrap.start(conf);

//        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?";
//        Map<String, Object> map = KLJdbc.queryForMap(KLJdbc.currentUse(), sql, "BUILDER","DIGITAL_TWIN_ENTITY");
//        System.out.println(map);
//        System.out.println(map.get("COUNT(*)"));

        //引擎重启后恢复创建的孪生体服务
        this.recoverDigitalService();

        // 将实体信息加载到js运行环境中
        this.loadEntitiesToScope();
    }

    /**
     * 删除网关和孪生体关联关系
     */
    void delGatewayTwinRela() {
        //孪生体id
        igniteCacheAble.delKey(Constant.DIGITAL_TWIN_CREATED_CODE);

        //孪生体实体id
        igniteCacheAble.delKey(Constant.DIGITAL_TWIN_ENTITY_CODE);

        //RedisUtil.delPrefix(Constant.DIGITAL_TWIN_ENTITY_PRE);
    }

    /**
     * 恢复孪生体实体id
     */
    void recoverDigitalTwinEntityIds() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntities();

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            for (DigitalTwinEntity digitalTwinEntity : digitalTwinEntities) {
                igniteCacheAble.addSetValue(Constant.DIGITAL_TWIN_ENTITY_CODE, digitalTwinEntity.getEntityCode());
            }
        }
    }

    /**
     * 引擎重启后恢复创建的孪生体服务
     * key: DIGITAL:TWIN:【twinCode】
     * hashKey: ip
     * value：status
     */
    private void recoverDigitalService() {
        Set<String> keys = igniteCacheAble.scanKeys("DIGITAL:TWIN:");
        for (String key : keys) {
            try {
                Map<Object, Object> ipEntries = igniteCacheAble.getHashEntries(key);
                if (null != ipEntries) {
                    Set<Object> ipSet = ipEntries.keySet();
                    String ip = (String) ipSet.toArray(new Object[0])[0];
                    String[] keyArr = key.split(":");
                    String twinCode = keyArr[2];
                    //本机IP
                    String hostIp = NetUtil.getFirstNonLoopbackAddress(true, false);
                    //初始化当前服务器上的孪生体服务
                    if (ip.equalsIgnoreCase(hostIp)) {
                        /*String url = "http://" + ip + ":7667/kunlun/digitalTwin/create";
                        Map methodParam = new HashMap();
                        methodParam.put("abilityCode", abilityCode);
                        methodParam.put("processCode", processCode);
                        methodParam.put("twinCode", twinCode);
                        log.info("初始化孪生体服务开始,url={},入参={}", url, JSON.toJSON(methodParam));
                        String resultStr = HttpUtil.post(url, JSON.toJSONString(methodParam));
                        System.out.println(resultStr);*/
                        digitalTwinService.createDigitalTwin(twinCode);
                        log.info("孪生体{}服务恢复完成", twinCode);
                    }
                }
            } catch (Exception e) {
                log.error("recoverDigitalService异常", e);
            }
        }
    }

    private void loadEntitiesToScope() {
        log.info("Load entities to java script scope start...");

        Stopwatch started = Stopwatch.createStarted();

        long total = entityMapper.total(null);

        long totalCycle = total / 1000 + 1;
        long limitCount = 0L;
        for (long start = 0; start < totalCycle; start++) {

            List<DigitalTwinEntity> entities = entityMapper.page(null, limitCount, 1000L);

            for (DigitalTwinEntity entity : entities) {
                DigitalEntitiesManager.getInstance().createEntity(entity);
            }

            limitCount += 1000;
        }

        log.info("Load entities to java script scope completed. Total consume [{}].", started.stop());
    }
}
