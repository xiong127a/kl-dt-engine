package com.xxl.job.schedule.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.admin.core.model.XxlJobUser;
import com.xxl.job.admin.dao.XxlJobUserDao;
import com.xxl.job.admin.service.XxlJobService;
import com.xxl.job.core.biz.model.ReturnT;
import com.zb.kl.common.APIResponse;
import com.zb.kl.common.ResponseCode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-14
 */
@Slf4j
@Service
@DS("xxl")
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class XxlJobAgencyService {

    @Value("${xxl.scheduled.used.account}")
    private String scheduledAccount;

    @Resource
    private XxlJobService xxlJobService;
    @Resource
    private XxlJobUserDao xxlJobUserDao;

    /**
     * page list
     *
     * @param start
     * @param length
     * @param jobGroup
     * @param jobDesc
     * @param executorHandler
     * @param author
     * @return
     */
    public Map<String, Object> pageList(int start, int length, int jobGroup, int triggerStatus, String jobDesc, String executorHandler, String author) {
        return xxlJobService.pageList(start, length, jobGroup, triggerStatus, jobDesc, executorHandler, author);
    }

    /**
     * list
     *
     * @param jobGroup
     * @param triggerStatus
     * @param jobDesc
     * @param executorHandler
     * @param author
     * @param executorParam
     * @author 2025-04-15 19:25
     * @return
     */
    public List<XxlJobInfo> list(int jobGroup, int triggerStatus, String jobDesc, String executorHandler, String author, String executorParam) {
        return xxlJobService.list(jobGroup, triggerStatus, jobDesc, executorHandler, author, executorParam);
    }

    /**
     * add job
     *
     * @param jobInfo
     * @return
     */
    public APIResponse<String> add(XxlJobInfo jobInfo) {
        ReturnT<String> addResp = xxlJobService.add(jobInfo, loadByAdmin());
        if (ReturnT.SUCCESS_CODE != addResp.getCode()) {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), addResp.getMsg());
        }
        return APIResponse.success(addResp.getContent());
    }

    /**
     * update job
     *
     * @param jobInfo
     * @return
     */
    public APIResponse<String> update(XxlJobInfo jobInfo) {
        ReturnT<String> updateResp = xxlJobService.update(jobInfo, loadByAdmin());
        if (ReturnT.SUCCESS_CODE != updateResp.getCode()) {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), updateResp.getMsg());
        }
        return APIResponse.success(updateResp.getContent());
    }

    /**
     * 保存或更新
     * @param jobInfo 任务信息
     * @author qianyue 2015-04-15 17:46
     * @return 响应
     */
    public APIResponse<String> addAndUpdate(XxlJobInfo jobInfo) {
        XxlJobInfo tempJobInfo = this.loadById(jobInfo.getId());
        if (tempJobInfo == null) {
            return this.add(jobInfo);
        }
        return this.update(jobInfo);
    }

    /**
     * load job
     * @param id job id
     * @return job info
     * @author qianyue
     */
    public XxlJobInfo loadById(@Param("id") int id) {
        return xxlJobService.loadById(id);
    }

    /**
     * remove job
     * 	 *
     * @param id
     * @return
     */
    public ReturnT<String> remove(int id) {
        return xxlJobService.remove(id);
    }

    /**
     * start job
     *
     * @param id
     * @return
     */
    public ReturnT<String> start(int id) {
        return xxlJobService.start(id);
    }

    /**
     * stop job
     *
     * @param id
     * @return
     */
    public ReturnT<String> stop(int id) {
        return xxlJobService.stop(id);
    }

    /**
     * trigger
     *
     * @param jobId
     * @param executorParam
     * @param addressList
     * @return
     */
    public ReturnT<String> trigger(int jobId, String executorParam, String addressList) {
        return xxlJobService.trigger(loadByAdmin(), jobId, executorParam, addressList);
    }

    /**
     * dashboard info
     *
     * @return
     */
    public Map<String,Object> dashboardInfo() {
        return xxlJobService.dashboardInfo();
    }

    /**
     * chart info
     *
     * @param startDate
     * @param endDate
     * @return
     */
    public ReturnT<Map<String,Object>> chartInfo(Date startDate, Date endDate) {
        return xxlJobService.chartInfo(startDate, endDate);
    }

    public XxlJobUser loadByAdmin() {
        return this.loadByUserName(scheduledAccount);
    }

    public XxlJobUser loadByUserName(String userName) {
        XxlJobUser xxlJobUser = xxlJobUserDao.loadByUserName(userName);
        if (xxlJobUser == null) {
            throw new RuntimeException("账号不存在[" + userName + "]");
        }
        return xxlJobUser;
     }
}
