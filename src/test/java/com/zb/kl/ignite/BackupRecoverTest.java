package com.zb.kl.ignite;

import com.zb.kl.TestApplication;
import org.junit.Test;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.annotation.Resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @date 2024/12/18 16:43
 * @author chenghuikang
 * @version 1.0
 * @description
 **/


public class BackupRecoverTest extends TestApplication {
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
