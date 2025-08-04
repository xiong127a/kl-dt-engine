package com.zb.kl.busi.service;

import com.zb.kl.config.WorkPCConfig;
import com.zb.kl.model.WorkPCStatusVo;

public interface WorkPCService {
    WorkPCConfig getWorkpcInfo();
    WorkPCStatusVo lock(String username);
}
