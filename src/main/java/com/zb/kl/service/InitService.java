package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.zb.kl.busi.service.DigitalTwinService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import lombok.extern.slf4j.Slf4j;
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
@DependsOn({"springContextUtil","igniteCacheUtil2"})
@Slf4j
@Service
public class InitService {
    @Resource
    private DigitalTwinService digitalTwinService;
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private IgniteCacheAble igniteCacheAble;

    /**
     * 初始化配置
     */
    @PostConstruct
    public void initSettings() {
        //this.delGatewayTwinRela();

        //this.recoverDigitalTwinEntityIds();

        //引擎重启后恢复创建的孪生体服务
        this.recoverDigitalService();
    }

    /**
     * 删除网关和孪生体关联关系
     */
    void delGatewayTwinRela() {
        //孪生体id
        igniteCacheAble.delKey(Constant.DIGITAL_TWIN_CREATED_CODE);

        //孪生体实体id
        igniteCacheAble.delKey(Constant.DIGITAL_TWIN_ENTITY_CODE);

        //孪生体更新时刘成使用的数据
        igniteCacheAble.delPrefix(Constant.DIGITAL_TWIN_UPDATE);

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
     * key: gateway:twinIp:【abilityCode】_【processCode】
     * hashKey: twinCode
     * value：ip
     */
    private void recoverDigitalService() {
        Set<String> hashKeys = igniteCacheAble.scanKeys("gateway:twinIp:");
        for (String hashKey : hashKeys) {
            try {
                Map<Object, Object> hashValues = igniteCacheAble.getHashEntries(hashKey);
                String abilityCodeProcessCode = hashKey.replace("gateway:twinIp:", "");
                String[] keyArr = abilityCodeProcessCode.split(":");
                String abilityCode = keyArr[0];
                String processCode = keyArr[1];
                for (Map.Entry<Object, Object> entry : hashValues.entrySet()) {
                    String twinCode = (String) entry.getKey();
                    String ip = (String) entry.getValue();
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
                        Response<Object> result = digitalTwinService.createDigitalTwin(Convert.toStr(processCode), Convert.toStr(twinCode), Convert.toStr(abilityCode));
                        log.info("孪生体{}服务恢复完成", twinCode);
                    }
                }
            } catch (Exception e) {
                log.error("recoverDigitalService异常,e={}", e);
            }
        }

    }

}
