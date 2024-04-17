package com.zb.kl.service;

import cn.hutool.core.collection.CollUtil;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.mapper.DigitalTwinEntityMapper2;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * 初始化方法
 **/
@Slf4j
@Service
public class InitService {
    @Resource
    private RedisUtil redisUtil;

    private static DigitalTwinEntityMapper2 digitalTwinEntityMapper;

    static {
        try {
            digitalTwinEntityMapper = (DigitalTwinEntityMapper2) Class.forName("com.zb.kl.mapper.DigitalTwinEntityMapperImpl").newInstance();
        } catch (Exception e) {
            log.error("Initialize digitalTwinEntityMapper error !");
        }
    }

    /**
     * 初始化配置
     */
    @PostConstruct
    public void initSettings() {
        this.delGatewayTwinRela();

        this.recoverDigitalTwinEntityIds();
    }

    /**
     * 删除网关和孪生体关联关系
     */
    void delGatewayTwinRela() {
        RedisUtil.delete(Constant.DIGITAL_TWIN_CREATED);

        RedisUtil.delete(Constant.DIGITAL_TWIN_ENTITY_ID);

        RedisUtil.delPrefix(Constant.DT_GATEWAY_CLUSTER);

        RedisUtil.delPrefix(Constant.DIGITAL_TWIN_UPDATE);

//        RedisUtil.delPrefix(Constant.DIGITAL_TWIN_ENTITY_PRE);
    }

    void recoverDigitalTwinEntityIds() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntityIds();

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            for (DigitalTwinEntity digitalTwinEntity : digitalTwinEntities) {
                RedisUtil.addSetValues(Constant.DIGITAL_TWIN_ENTITY_ID, digitalTwinEntity.getDigitalTwinEntityId());
            }
        }
    }

}
