package com.xxl.job.schedule.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.service.IJobInfoService;
import com.xxl.job.schedule.service.IScheduledJobInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-15
 */
@Slf4j
@Service
@Transactional
public class JobInfoServiceImpl implements IJobInfoService {

    @Value("${xxl.scheduled.used.group}")
    private Integer scheduledGroup;

    @Resource
    private SSEManager sseManager;
    @Resource
    private XxlJobAgencyService xxlJobAgencyService;
    @Resource
    private IScheduledJobInfoService scheduledJobInfoService;

    public void connect(String clientId, String sessionId, SseEmitter sseEmitter) {
        this.disconnect(clientId, sessionId, sseEmitter);

        sseManager.add(clientId, sseEmitter);

        LambdaQueryWrapper<ScheduledJobInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ScheduledJobInfo::getCreatorId, clientId);
        List<ScheduledJobInfo> list = scheduledJobInfoService.list(wrapper);
        for (ScheduledJobInfo scheduledJobInfo : list) {
            scheduledJobInfoService.addAndUpdate(scheduledJobInfo);
        }
    }

    public void disconnect(String clientId, String sessionId, SseEmitter sseEmitter) {
        sseManager.remove(clientId, sseEmitter);

        LambdaQueryWrapper<ScheduledJobInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ScheduledJobInfo::getCreatorId, clientId);
        List<ScheduledJobInfo> list = scheduledJobInfoService.list(wrapper);
        for (ScheduledJobInfo scheduledJobInfo : list) {
            List<XxlJobInfo> tempList = xxlJobAgencyService.list(scheduledGroup, -1, "", "", "", scheduledJobInfo.getId());
            if (ObjectUtil.isNotEmpty(tempList)) {
                XxlJobInfo jobInfo = tempList.get(0);
                xxlJobAgencyService.remove(jobInfo.getId());
            }
        }
    }
}
