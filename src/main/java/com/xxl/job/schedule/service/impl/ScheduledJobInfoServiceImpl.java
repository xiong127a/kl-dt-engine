package com.xxl.job.schedule.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.admin.core.model.XxlJobUser;
import com.xxl.job.admin.dao.XxlJobUserDao;
import com.xxl.job.admin.service.XxlJobService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.mapper.ScheduledJobInfoMapper;
import com.xxl.job.schedule.service.IScheduledJobInfoService;
import com.zb.kl.common.ResponseCode;
import com.zb.kl.exception.CommonException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zb.kl.common.APIResponse;

import javax.annotation.Resource;

/**
 * <p>
 * 定时任务信息 服务实现类
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@Slf4j
@Service
@Transactional
public class ScheduledJobInfoServiceImpl extends ServiceImpl<ScheduledJobInfoMapper, ScheduledJobInfo> implements IScheduledJobInfoService {

    @Value("${xxl.scheduled.used.group}")
    private Integer scheduledGroup;
    @Value("${xxl.scheduled.used.executorHandler}")
    private String scheduledExecutorHandler;

    @Autowired
    private ObjectMapper objectMapper;
    @Resource
    private XxlJobAgencyService xxlJobAgencyService;

    @Override
    public APIResponse<List<ScheduledJobInfo>> getScheduledJobInfoList(ScheduledJobInfo scheduledJobInfo){
        APIResponse<List<ScheduledJobInfo>> response=new APIResponse<>();
        try{
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoList,定时任务信息查询列表的请求参数为:{}",JSONObject.toJSONString(scheduledJobInfo));
            List<ScheduledJobInfo> list=new ArrayList<>();
            if(ObjectUtil.isNotEmpty(scheduledJobInfo)){
                Map<String, Object> map = objectMapper.convertValue(scheduledJobInfo, new TypeReference<Map<String, Object>>() {
                });
                Map<String, Object> columnMap = map.entrySet().stream().filter(v -> ObjectUtil.isNotEmpty(v.getValue())).collect(Collectors.toMap(k -> StrUtil.toUnderlineCase(k.getKey()), v -> v.getValue()));
                list = this.listByMap(columnMap);
                response=APIResponse.success(list);
            }
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoList,定时任务信息查询列表的响应参数为:{}",JSONObject.toJSONString(response));
        }catch (Exception e){
            log.error("ScheduledJobInfoServiceImpl.getScheduledJobInfoList,定时任务信息查询列表异常:{}", e.getMessage());
        }
        return response;
    }

    @Override
    public APIResponse<IPage<ScheduledJobInfo>> getScheduledJobInfoPageList(String search, String userId, Long current, Long size){
        APIResponse<IPage<ScheduledJobInfo>> response = APIResponse.failure();
        try{
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoPageList,定时任务信息分页查询列表的请求参数为::search:{}, userId:{}, current:{}, size:{}", search, userId, current, size);
            LambdaQueryWrapper<ScheduledJobInfo> wrapper = new LambdaQueryWrapper<>();
            if (StrUtil.isNotEmpty(search)) {
                wrapper.and( w -> {
                    w.like(ScheduledJobInfo::getName, search).or();
                    w.like(ScheduledJobInfo::getAgentName, search);
                });
            }
            if (StrUtil.isNotEmpty(userId)) {
                wrapper.eq(ScheduledJobInfo::getCreatorId, userId);
            }
            if (current == null || size == null) {
                return APIResponse.failure(ResponseCode.FAILED.getCode(), "分页参数异常");
            }
            response = APIResponse.success(this.page(new Page<>(current, size), wrapper));
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoPageList,定时任务信息分页查询列表的响应参数为:{}",JSONObject.toJSONString(response));
        }catch (Exception e){
            log.error("ScheduledJobInfoServiceImpl.getScheduledJobInfoPageList,定时任务信息分页查询列表的异常:{}", e.getMessage());
        }
        return response;
    }

    @Override
    public APIResponse<ScheduledJobInfo> getScheduledJobInfoDetailById(String id) {
        APIResponse<ScheduledJobInfo> response = new APIResponse<>();
        try {
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoDetailById,定时任务信息的详情的请求参数id为:{}", id);
            ScheduledJobInfo scheduledJobInfo = new ScheduledJobInfo();
            if (StrUtil.isNotBlank(id)) {
                scheduledJobInfo = this.getById(id);
            }
            response = APIResponse.success(scheduledJobInfo);
            log.info("ScheduledJobInfoServiceImpl.getScheduledJobInfoDetailById,定时任务信息的详情的请求参数id为:{}", JSONObject.toJSONString(response));
        } catch (Exception e) {
            log.error("ScheduledJobInfoServiceImpl.getScheduledJobInfoDetailById,定时任务信息的详情的请求异常,异常信息为:{}", e.getMessage());
            response = APIResponse.failure(1, e.getMessage());
        }
        return response;
    }


    @Override
    public APIResponse<Object> saveOrUpdateScheduledJobInfo(ScheduledJobInfo scheduledJobInfo){
        APIResponse<Object> response = APIResponse.failure();
        try{
            log.info("ScheduledJobInfoServiceImpl.saveOrUpdateScheduledJobInfo,定时任务信息新增或者修改的请求参数为:{}", JSONObject.toJSONString(scheduledJobInfo));
            if (!this.check(scheduledJobInfo)) {
                return APIResponse.failure(ResponseCode.FAILED.getCode(), "参数校验失败!");
            }
            LocalDateTime nowTime = LocalDateTime.now();
            if(StrUtil.isNotBlank(scheduledJobInfo.getId())){
                scheduledJobInfo.setUpdateTime(nowTime);
            }else {
                scheduledJobInfo.setId(IdUtil.simpleUUID());
                scheduledJobInfo.setCreateTime(nowTime);
                scheduledJobInfo.setUpdateTime(nowTime);
            }
            boolean flag = this.saveOrUpdate(scheduledJobInfo);
            if(flag){
                response= APIResponse.success(0,"成功!");
            }else {
                response=APIResponse.failure(1,"失败!");
            }

            this.addAndUpdate(scheduledJobInfo);
            log.info("ScheduledJobInfoServiceImpl.saveOrUpdateScheduledJobInfo,定时任务信息新增或者修改的响应参数为:{}", JSONObject.toJSONString(response));
        }catch (Exception e){
            log.error("ScheduledJobInfoServiceImpl.saveOrUpdateScheduledJobInfo,定时任务信息新增或者修改的异常:{}", e.getMessage());
            throw new CommonException("保存或更新失败！");
        }
        return response;
    }

    public APIResponse<Object> addAndUpdate(ScheduledJobInfo scheduledJobInfo) {
        APIResponse<Object> response = APIResponse.failure();
        try {
            XxlJobInfo jobInfo = null;
            if (StrUtil.isNotBlank(scheduledJobInfo.getId())) {
                List<XxlJobInfo> list = xxlJobAgencyService.list(scheduledGroup, -1, "", "", "", scheduledJobInfo.getId());
                if (ObjectUtil.isNotEmpty(list)) {
                    jobInfo = list.get(0);
                }
            }
            if (jobInfo == null) {
                jobInfo = new XxlJobInfo();
            }
            this.fillXxlJobInfo(jobInfo, scheduledJobInfo);
            APIResponse<String> resp = xxlJobAgencyService.addAndUpdate(jobInfo);
            if (ResponseCode.SUCCESS.getCode().equals(resp.getCode())) {
                response = APIResponse.success(resp.getData());
            }
        } catch (Exception e) {
            log.error("ScheduledJobInfoServiceImpl.addAndUpdate, 平台任务新增或修改的异常:{}", e.getMessage());
            throw new CommonException("平台新增或更新失败！");
        }
        return response;
    }

    public XxlJobInfo fillXxlJobInfo(XxlJobInfo jobInfo, ScheduledJobInfo scheduledJobInfo){
//        if (StrUtil.isNotBlank(scheduledJobInfo.getId())) {
//            jobInfo.setId(Integer.parseInt(scheduledJobInfo.getId()));
//        }
        jobInfo.setGlueType("BEAN");
        jobInfo.setGlueSource("");
        jobInfo.setGlueRemark("");
        jobInfo.setJobGroup(scheduledGroup);
        jobInfo.setAlarmEmail("");
        jobInfo.setScheduleType("CRON");
        jobInfo.setMisfireStrategy("DO_NOTHING");
        jobInfo.setExecutorRouteStrategy("FIRST");
        jobInfo.setExecutorHandler(scheduledExecutorHandler);
        jobInfo.setExecutorParam(scheduledJobInfo.getId());
        jobInfo.setExecutorBlockStrategy("SERIAL_EXECUTION");
        jobInfo.setExecutorTimeout(0);
        jobInfo.setExecutorFailRetryCount(0);
        jobInfo.setChildJobId("");
        jobInfo.setTriggerStatus(scheduledJobInfo.getStatus() ? 1 : 0);
        jobInfo.setTriggerLastTime(0);
        jobInfo.setTriggerNextTime(0);

        jobInfo.setJobDesc(scheduledJobInfo.getName());
        jobInfo.setAuthor(scheduledJobInfo.getCreatorId());
        jobInfo.setScheduleConf(scheduledJobInfo.getCron());

        return jobInfo;
    }

    public boolean check(ScheduledJobInfo scheduledJobInfo) {
        if (StrUtil.isEmpty(scheduledJobInfo.getName())) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getPromt())) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getAgentId()) || StrUtil.isEmpty(scheduledJobInfo.getAgentName())) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getCron())) {
            return false;
        }
        if (scheduledJobInfo.getStatus() == null) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getCreatorId())) {
            return false;
        }
        return true;
    }

    @Override
    public APIResponse<Object> deleteScheduledJobInfo(String id) {
        APIResponse<Object> response = new APIResponse<>();
        try{
            log.info("ScheduledJobInfoServiceImpl.deleteScheduledJobInfo,定时任务信息删除的请求参数为:{}",id);
            if(StrUtil.isNotBlank(id)){
                ReturnT<String> removeResp = xxlJobAgencyService.remove(Integer.parseInt(id));
                if(ReturnT.SUCCESS_CODE != removeResp.getCode()){
                    throw new CommonException("平台任务删除失败！");
                }
                boolean flag = this.removeById(id);
                if(flag){
                    response=APIResponse.success(0,"删除成功!");
                }else {
                    response=APIResponse.failure(1,"删除失败!");
                }
            }
            log.info("ScheduledJobInfoServiceImpl.deleteScheduledJobInfo,定时任务信息删除的响应参数为:{}",JSONObject.toJSONString(response));
        }catch (Exception e){
            log.error("ScheduledJobInfoServiceImpl.deleteScheduledJobInfo,定时任务信息删除异常:{}", e.getMessage());
            throw new CommonException("定时任务删除失败！");
        }
        return response;
    }

    @Override
    public APIResponse<Object> start(int id) {
        return toAPIResponse(xxlJobAgencyService.start(id));
    }

    @Override
    public APIResponse<Object> stop(int id) {
        return toAPIResponse(xxlJobAgencyService.stop(id));
    }

    @Override
    public APIResponse<Object> trigger(int jobId, String executorParam, String addressList) {
        return toAPIResponse(xxlJobAgencyService.trigger(jobId, executorParam, addressList));
    }

    @Override
    public Map<String, Object> dashboardInfo() {
        return xxlJobAgencyService.dashboardInfo();
    }

    @Override
    public ReturnT<Map<String, Object>> chartInfo(Date startDate, Date endDate) {
        return xxlJobAgencyService.chartInfo(startDate, endDate);
    }

    public APIResponse<Object> toAPIResponse(ReturnT<String> returnT) {
        if (ReturnT.SUCCESS_CODE == returnT.getCode()) {
            return APIResponse.success(ResponseCode.SUCCESS.getCode(), returnT.getMsg(), returnT.getContent());
        } else {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), returnT.getMsg(), returnT.getContent());
        }
    }
}