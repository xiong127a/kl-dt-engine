package com.zb.kl.ignite;

import com.zb.kl.KlDtEngineApplication;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import javax.annotation.Resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

/**
 * @date 2024/12/18 16:43
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RunWith(SpringRunner.class)
@AutoConfigureMockMvc
@SpringBootTest(classes = KlDtEngineApplication.class)
public class BackupRecoverTest {
    @Resource
    private MockMvc mockMvc;

    @Test
    public void helloWorldTest() throws Exception {
        this.mockMvc.perform(get("/backup/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello, Users!"));
    }

    @Test
    public void createSnapshotTest() throws Exception {
        this.mockMvc.perform(get("/backup/createSnapshot?snapshotName=x"))
                .andExpect(status().isOk());
    }
}
