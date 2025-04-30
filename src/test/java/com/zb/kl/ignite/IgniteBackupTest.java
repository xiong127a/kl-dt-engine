package com.zb.kl.ignite;

import com.zb.kl.KlDtEngineApplication;
import org.apache.ignite.Ignite;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import jakarta.annotation.Resource;

/**
 * @date 2024/12/18 15:49
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@SpringBootTest(classes = KlDtEngineApplication.class)
@RunWith(SpringRunner.class)
public class IgniteBackupTest {

    @Resource
    private Ignite ignite;

    @Test
    public void testDestroyCache(){
        ignite.destroyCache("SQL_BUILDER_teST");
//        ignite.destroyCaches(List.of("BUILDER",
//                "builder_aspect",
//                "builder_relation",
//                "builder_twinning",
//                "builder_twinning_version",
//                "digital_system_path",
//                "instance_twin",
//                "builder_data_schema",
//                "digital_twin_entity",
//                "digital_twin_entity_relation",
//                "ignite-sys-cache",
//                "engineCache",
//                "redisCache",
//                "SQL_BUILDER_DIGITAL_TWIN_ENTITY",
//                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_RELATION",
//                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_ALIAS"));
    }

    @Test
    public void restore(){
        ignite.snapshot().restoreSnapshot("aaaaaaa",null);
    }
}
