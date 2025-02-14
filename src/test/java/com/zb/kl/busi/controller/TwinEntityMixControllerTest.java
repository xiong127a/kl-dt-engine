package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.TwinEntityMixService;
import com.zb.kl.entity.EntityStartMix;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class TwinEntityMixControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TwinEntityMixService twinEntityMixService;

    @InjectMocks
    private TwinEntityMixController twinEntityMixController;

    @Before
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(twinEntityMixController).build();
    }

    @Test
    public void buildWaitMixEntity_Success_ReturnsSuccessResponse() throws Exception {
        // 准备
        EntityStartMix mockEntityStartMix = new EntityStartMix();
        when(twinEntityMixService.buildWaitMixEntity(anyString(), anyString())).thenReturn(mockEntityStartMix);

        mockMvc.perform(get("/entityMix/buildWaitMixEntity")
                .param("primaryEntityCode", "primaryCode")
                .param("secondaryEntityCode", "secondaryCode")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isNotEmpty());
    }

    @Test
    public void buildWaitMixEntity_Exception_ReturnsFailureResponse() throws Exception {
        // 准备
        when(twinEntityMixService.buildWaitMixEntity(anyString(), anyString())).thenThrow(new RuntimeException("Service error"));

        mockMvc.perform(get("/entityMix/buildWaitMixEntity")
                .param("primaryEntityCode", "primaryCode")
                .param("secondaryEntityCode", "secondaryCode")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Service error"));
    }

    @Test
    public void verifyEntityCode_EntityExists_ReturnsTrue() throws Exception {
        // 准备
        when(twinEntityMixService.verifyEntityCode(anyString())).thenReturn(true);

        mockMvc.perform(post("/entityMix/verifyEntityCode")
                        .param("entityCode", "existingCode")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    public void verifyEntityCode_EntityDoesNotExist_ReturnsFalse() throws Exception {
        // 准备
        when(twinEntityMixService.verifyEntityCode(anyString())).thenReturn(false);

        mockMvc.perform(post("/entityMix/verifyEntityCode")
                        .param("entityCode", "nonExistingCode")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(false));
    }

    @Test
    public void verifyEntityCode_ServiceThrowsException_ReturnsFailureResponse() throws Exception {
        // 准备
        when(twinEntityMixService.verifyEntityCode(anyString())).thenThrow(new RuntimeException("Service error"));

        mockMvc.perform(post("/entityMix/verifyEntityCode")
                        .param("entityCode", "errorCode")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Service error"));
    }

    public static boolean isPalindrome(String str) {
        int left = 0;
        int right = str.length() - 1;

        while (left < right) {
            if (str.charAt(left) != str.charAt(right)) {
                return false;
            }
            left++;
            right--;
        }

        return true;
    }




}
