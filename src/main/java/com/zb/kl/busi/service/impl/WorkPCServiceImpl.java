package com.zb.kl.busi.service.impl;

import com.zb.kl.busi.service.WorkPCService;
import com.zb.kl.config.WorkPCConfig;
import com.zb.kl.model.WorkPCStatusVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class WorkPCServiceImpl implements WorkPCService {

    // private WorkPCInfoVo workPCInfoVo = null;

    @Autowired
    private WorkPCConfig workPCconfig;

    private WorkPCStatusVo workPCStatusVo = new WorkPCStatusVo();

    /*public WorkPCServiceImpl(@Value("${workpc.url}") String workpcUrl) {
        this.workPCInfoVo = new WorkPCInfoVo(workpcUrl);
    }*/

    /**
     * 分身机每次锁定十秒钟
     */
    private final static long LOCK_EXPIRY_SECONDS = 10;

    /**
     * 获取分身机信息
     * @return
     */
    public WorkPCConfig getWorkPCConfig() {
        WorkPCConfig res = new WorkPCConfig();
        res.setUrl(workPCconfig.getUrl());
        res.setLockApi(workPCconfig.getLockApi());
        return res;
    }


    /**
     * 分身机锁定方法
     * 如何判断分身机是否锁定成功：
     * 1.返回的WorkPCStatusVo对象不为空；
     * 2.WorkPCStatusVo对象的username和请求锁定参数username相同。
     * 注意：每次锁定有效时长是10s中，使用分身机的客户端或者定时任务 锁定成功后 需要每10以内的频次多次加锁 来延续锁定状态。
     * @param username
     * @return
     */
    public synchronized WorkPCStatusVo lock(String username) {
        freshLockInfo();
        String lockUsername = workPCStatusVo.getUsername();
        /**
         * 当分身机当前锁定用户和请求锁定用户是同一个时 或者 分身机没有被占用（此时lockUsername是空）
         * 则进行分身机占用信息及时间戳设置
         */
        if (StringUtils.isEmpty(lockUsername) || StringUtils.equals(username, lockUsername)) {
            LocalDateTime now = LocalDateTime.now();
            workPCStatusVo.setLockTime(now); // 设置此次占用时间戳
            workPCStatusVo.setUsername(username); // 设置占用用户的用户名
            workPCStatusVo.setLocked(true); // 设置占用状态
        }
        return workPCStatusVo;
    }

    /**
     * 刷新分身机锁定状态。
     * 在获取分身机信息、锁定分身机操作时 先调用该方法刷新分身机信息
     */
    private synchronized void freshLockInfo() {
        LocalDateTime lockTime = workPCStatusVo.getLockTime();
        LocalDateTime now = LocalDateTime.now();

        /**
         * 当分身机lockTime是空 或者上次锁定时间戳是十秒钟之前的 则进行分身机占用解锁操作
         */
        if (lockTime == null || now.isAfter(lockTime.plusSeconds(LOCK_EXPIRY_SECONDS))) {
            workPCStatusVo.setLocked(false);
            workPCStatusVo.setLockTime(null);
            workPCStatusVo.setUsername("");
        }
    }
}
