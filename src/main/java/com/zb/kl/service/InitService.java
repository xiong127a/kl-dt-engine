package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.jdbckl.DataSourceConf;
import com.zb.kl.kldtcommons.jdbckl.JDBCBootstrap;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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
    //工具智能体集合
    public static final List<Class<?>> TOOL_AGENT_CLASSES = new ArrayList<>();

    @Resource
    private DigitalTwinService digitalTwinService;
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
    //工具智能体
    @Value("${agent.toolAgentsCode}")
    private String toolAgentsCode;
    @Value("${agent.toolAgentsClassPath}")
    private String toolAgentsClassPath;

    //本体
    @Value("${ontology.code}")
    private String ontologyCode;

    @Resource
    private YmlPropConfig ymlPropConfig;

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
        //边缘端启动时扫描工具智能体
//        if ("edge".equals(ymlPropConfig.getIgniteExecuteModel())) {
//            initToolAgent();
//        }
    }

    /**
     * 扫描工具智能体
     */
    private void initToolAgent() {
        // 初始化TOOL_AGENT_CLASSES
        List<String> classNames = List.of(toolAgentsClassPath.split(","));
        for (String name : classNames) {
            try {
                TOOL_AGENT_CLASSES.add(Class.forName(name));
            } catch (Exception ignored) {
                log.warn("未找到类,请检查包路径是否正确: {}", name);
            }
        }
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
        List<DigitalTwinEntity> digitalTwinEntities = entityMapper.listDigitalSystemEntities();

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
        List<String> twinCodes = List.of(toolAgentsCode.split(","));
        if (CollUtil.isNotEmpty(twinCodes)) {
            for (String twinCode : twinCodes) {
                try {
                    log.info("初始化孪生体[{}]开始", twinCode);
                    digitalTwinService.createDigitalTwin(twinCode);
                    log.info("初始化孪生体[{}]成功", twinCode);
                } catch (Exception e) {
                    log.error("初始化孪生体[{}]异常,e={}", twinCode, e);
                }
            }
        }

        List<String> ontologyCodes = List.of(ontologyCode.split(","));
        if (CollUtil.isNotEmpty(ontologyCodes)) {
            for (String twinCode : ontologyCodes) {
                try {
                    log.info("初始化孪生体[{}]开始", twinCode);
                    digitalTwinService.createDigitalTwin(twinCode);
                    log.info("初始化孪生体[{}]成功", twinCode);
                } catch (Exception e) {
                    log.error("初始化孪生体[{}]异常", twinCode, e);
                }
            }
        }
        for (String key : keys) {
            String twinCode = null;
            try {
                Map<Object, Object> ipEntries = igniteCacheAble.getHashEntries(key);
                if (null != ipEntries) {
                    Set<Object> ipSet = ipEntries.keySet();
                    String ip = (String) ipSet.toArray(new Object[0])[0];
                    String[] keyArr = key.split(":");
                    twinCode = keyArr[2];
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
                        log.info("孪生体[{}]服务恢复完成", twinCode);
                    }
                }
            } catch (Exception e) {
                log.error("孪生体[{}]恢复异常", twinCode, e);
            }
        }
    }

}
