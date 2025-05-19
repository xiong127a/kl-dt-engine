package com.xxl.job.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xxl.job.admin.core.model.XxlJobUser;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.vo.ScheduledJobInfoVo;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.zb.kl.common.APIResponse;
import com.zb.kl.common.PageInfo;

import java.util.Date;
import java.util.List;
import java.util.Map;


/**
 * <p>
 * 定时任务信息 服务类
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
public interface IScheduledJobInfoService extends IService<ScheduledJobInfo> {

    /**
     * 分页查询列表
     * @param search 搜索关键词
     * @param userId 用户id
     * @param current 当前页
     * @param size 页大小
     * @return 分页响应
     */
    APIResponse<IPage<ScheduledJobInfo>> getScheduledJobInfoPageList(String search, String userId, Long current, Long size);

    /**
     * 按条件查询列表
     * @param scheduledJobInfo 查询的数据的字段名和字段值
     * @return 响应
     */
    APIResponse<List<ScheduledJobInfo>> getScheduledJobInfoList(ScheduledJobInfo scheduledJobInfo);

    /**
     * 根据id查询详情
     * @param id 主键id
     * @return
     */
    APIResponse<ScheduledJobInfo> getScheduledJobInfoDetailById(String id);

    /**
     * 新增或者更新
     * @param scheduledJobInfo 需要处理的对象
     * @return
     */
    APIResponse<Object> saveOrUpdateScheduledJobInfo(ScheduledJobInfo scheduledJobInfo);

    /**
     * 平台任务新增或更新
     * @param scheduledJobInfo 任务
     * @return 响应
     */
    APIResponse<Object> addAndUpdate(ScheduledJobInfo scheduledJobInfo);

    /**
     * 按条件进行删除
     * @param ids 主键id,多个之间用逗号分隔
     * @return
     */
    APIResponse<Object> deleteScheduledJobInfo(String ids);

    /**
     * start job
     *
     * @param id
     * @return
     */
    public APIResponse<Object> start(String id);

    /**
     * stop job
     *
     * @param id
     * @return
     */
    public APIResponse<Object> stop(String id);

    /**
     * trigger
     *
     * @param jobId
     * @param executorParam
     * @param addressList
     * @return
     */
    public APIResponse<Object> trigger(int jobId, String executorParam, String addressList);

    /**
     * 执行任务
     * @param id 任务id
     * @return 响应
     */
    APIResponse<Object> executeTask(String id);

    /**
     * dashboard info
     *
     * @return
     */
    public Map<String,Object> dashboardInfo();

    /**
     * chart info
     *
     * @param startDate
     * @param endDate
     * @return
     */
    public ReturnT<Map<String,Object>> chartInfo(Date startDate, Date endDate);
}