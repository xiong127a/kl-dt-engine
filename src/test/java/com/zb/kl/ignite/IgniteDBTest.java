package com.zb.kl.ignite;

import com.zb.kl.TestApplication;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import jakarta.annotation.Resource;

/**
 * @date 2024/7/30 16:17
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class IgniteDBTest extends TestApplication {
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;

    @Test
    public void getById(){
        DigitalTwinEntity digitalTwin = digitalTwinEntityMapper.getById("0c249cfd-1478-4688-8792-fb27acfc6562");

        log.info("String result [{}]", digitalTwin);
    }

}
