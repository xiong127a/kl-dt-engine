package com.zb.kl.test.knowledgeGraph;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeCreateDto;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;


/**
 * 生成子图测试
 */
@Slf4j
public class NebulaTest {

    /**
     * 生成保存子图nGQL
     */
    @Test
    public void testDataTypeTransfer() {
        System.out.println(DataType.toNebulaDataType("String"));;
        System.out.println(DataType.toNebulaDataType("Double"));;
        System.out.println(DataType.toNebulaDataType("DateTime"));;
        System.out.println(DataType.toNebulaDataType("datetime"));;
        System.out.println(DataType.toNebulaDataType(""));
        System.out.println(DataType.toNebulaDataType("543543"));

    }

}
