package com.zb.kl.test;

import com.zb.kl.KlDtEngineApplication;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;

/**
 * @date 2024/7/30 16:17
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@SpringBootTest(classes = KlDtEngineApplication.class)
@RunWith(SpringRunner.class)
public class IgniteDBTest {
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;

    @Test
    public void getById(){
        DigitalTwinEntity digitalTwin = digitalTwinEntityMapper.getById("0c249cfd-1478-4688-8792-fb27acfc6562");

        log.info("String result [{}]", digitalTwin);
    }

}
