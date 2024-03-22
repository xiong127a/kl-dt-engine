package com.zb.kl.service;

import com.zb.kl.constant.Constant;
import com.zb.kl.kldtcommons.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * 初始化方法
 **/
@Slf4j
@Service
public class InitService {
    @Resource
    private RedisUtil redisUtil;

    /**
     * 初始化配置
     */
    @PostConstruct
    public void initSettings() {
        this.delGatewayTwinRela();
    }

    /**
     * 删除网关和孪生体关联关系
     */
    void delGatewayTwinRela() {
        RedisUtil.delete(Constant.DIGITAL_TWIN_CREATED);

        RedisUtil.delete(Constant.DIGITAL_TWIN_ENTITY_ID);

        RedisUtil.delPrefix(Constant.DT_GATEWAY_CLUSTER);
    }

}
