package com.zb.kl.busi.controller;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zb.kl.TestApplication;
import com.zb.kl.kldtskeleton.entity.DynamicCreationTableInfo;
import com.zb.kl.kldtskeleton.mapper.DynamicCreationTableInfoMapper;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * @date 2025/2/27 11:30
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class DynamicCreationTableInfoTest extends TestApplication {
    @Resource
    DynamicCreationTableInfoMapper dynamicCreationTableInfoMapper;

    @Test
    public void testInsert() {
        DynamicCreationTableInfo tableInfo = DynamicCreationTableInfo.builder()
                .id(UUID.fastUUID().toString())
                .tableName("table1")
                .createTime(new Date())
                .updateTime(new Date())
                .build();
        dynamicCreationTableInfoMapper.insert(tableInfo);
    }

    @Test
    public void testSelect() {
        List<DynamicCreationTableInfo> dynamicCreationTableInfos = dynamicCreationTableInfoMapper.selectList(Wrappers.lambdaQuery(DynamicCreationTableInfo.class));

        dynamicCreationTableInfos.forEach(System.out::println);
    }

    @Test
    public void testUpdate() {
        DynamicCreationTableInfo tableInfo = DynamicCreationTableInfo.builder()
                .id("1")
                .tableName("table1")
                .updateTime(new Date())
                .build();
        dynamicCreationTableInfoMapper.updateById(tableInfo);
    }

    @Test
    public void testDelete() {
        dynamicCreationTableInfoMapper.delete(Wrappers.lambdaQuery(DynamicCreationTableInfo.class)
                .eq(DynamicCreationTableInfo::getTableName, "table1"));
    }
}
