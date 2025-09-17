package com.zb.kl.schedule;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zb.kl.kldtskeleton.entity.DigitalThreadEntity2;
import com.zb.kl.kldtskeleton.managers.DigitalThreadManager;
import com.zb.kl.mapper.DigitalThreadEntity2Mapper;
import jakarta.annotation.Resource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @date 2024/10/9 17:44
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Component
public class DigitalThreadSchedule {
    @Resource
    private DigitalThreadEntity2Mapper digitalThreadEntity2Mapper;

    @Scheduled(cron = "0 0/1 * * * ?")
    public void cacheDigitalThread() {
        List<DigitalThreadEntity2> digitalThreadEntities = digitalThreadEntity2Mapper.selectList(Wrappers.lambdaQuery(DigitalThreadEntity2.class)
                .eq(DigitalThreadEntity2::getDeleteFlag, 0));

        DigitalThreadManager digitalThreadManager = DigitalThreadManager.getInstance();
        digitalThreadManager.removeAll();

        for (DigitalThreadEntity2 digitalThreadEntity : digitalThreadEntities) {
            digitalThreadManager.createEntity(digitalThreadEntity);
        }
    }
}
