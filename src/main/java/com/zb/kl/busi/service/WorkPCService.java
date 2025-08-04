package com.zb.kl.busi.service;

import com.zb.kl.config.WorkPCConfig;
import com.zb.kl.model.WorkPCStatusVo;

public interface WorkPCService {
    WorkPCConfig getWorkPCConfig();

    /**
     * 分身机锁定方法
     * 如何判断分身机是否锁定成功：
     * 1.返回的WorkPCStatusVo对象不为空；
     * 2.WorkPCStatusVo对象的username和请求锁定参数username相同。
     * 注意：每次锁定有效时长是10s中，使用分身机的客户端或者定时任务 锁定成功后 需要每10以内的频次多次加锁 来延续锁定状态。
     * @param username
     * @return
     */
    WorkPCStatusVo lock(String username);
}
