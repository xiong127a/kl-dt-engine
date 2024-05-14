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
            digitalTwinEntityMapper = (DigitalTwinEntityMapper2) Class.forName("com.zb.kl.mapper.DigitalTwinEntityMapperImpl").getDeclaredConstructor().newInstance();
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

        //引擎重启后恢复创建的孪生体服务
        //this.recoverDigitalService();
    }

    /**
     * 删除网关和孪生体关联关系
     */
    void delGatewayTwinRela() {
        //孪生体id
        RedisUtil.delete(Constant.DIGITAL_TWIN_CREATED);

        //孪生体实体id
        RedisUtil.delete(Constant.DIGITAL_TWIN_ENTITY_ID);

        //孪生体更新时刘成使用的数据
        RedisUtil.delPrefix(Constant.DIGITAL_TWIN_UPDATE);

        //RedisUtil.delPrefix(Constant.DIGITAL_TWIN_ENTITY_PRE);
    }

    /**
     * 恢复孪生体实体id
     */
    void recoverDigitalTwinEntityIds() {
        List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listDigitalSystemEntityIds();

        if (CollUtil.isNotEmpty(digitalTwinEntities)) {
            for (DigitalTwinEntity digitalTwinEntity : digitalTwinEntities) {
                RedisUtil.addSetValues(Constant.DIGITAL_TWIN_ENTITY_ID, digitalTwinEntity.getDigitalTwinEntityId());
            }
        }
    }

    /**
     * 引擎重启后恢复创建的孪生体服务
     */
    private void recoverDigitalService() {

    }

}
