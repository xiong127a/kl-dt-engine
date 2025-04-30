package com.xxl.job.schedule.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.cron.CronUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cronutils.builder.CronBuilder;
import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinition;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.field.value.SpecialChar;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.mapper.ScheduledJobInfoMapper;
import com.xxl.job.schedule.model.*;
import com.xxl.job.schedule.service.IScheduledJobInfoService;
import com.zb.kl.common.ResponseCode;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import com.zb.kl.webservice.service.DigitalTwinApiService;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.internal.util.typedef.internal.D;
import org.apache.ignite.internal.util.typedef.internal.S;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zb.kl.common.APIResponse;

import javax.annotation.Resource;

import static com.cronutils.model.field.expression.FieldExpressionFactory.*;
import static com.cronutils.model.field.expression.FieldExpressionFactory.on;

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
@DS("schedule")
@Transactional()
public class ScheduledJobInfoServiceImpl extends ServiceImpl<ScheduledJobInfoMapper, ScheduledJobInfo> implements IScheduledJobInfoService {

    @Value("${xxl.scheduled.used.group}")
    private Integer scheduledGroup;
    @Value("${xxl.scheduled.used.executorHandler}")
    private String scheduledExecutorHandler;
    @Value("${server.port}")
    private String serverPort;

    @Autowired
    private ObjectMapper objectMapper;
    @Resource
    private XxlJobAgencyService xxlJobAgencyService;
    @Resource
    private DigitalTwinApiService digitalTwinApiService;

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
            wrapper.orderByDesc(ScheduledJobInfo::getCreateTime);
            Page<ScheduledJobInfo> page = this.page(new Page<>(current, size), wrapper);
            page.getRecords().forEach(v -> {
                TriggerConf triggerConf = v.getTriggerConf();
                if (ObjectUtil.isNotEmpty(triggerConf)) {
                    LocalDate now = LocalDate.now();
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                    LocalDate beginTime = LocalDate.parse(triggerConf.getBeginTime(), formatter);
                    LocalDate endTime = LocalDate.parse(triggerConf.getEndTime(), formatter);
                    if (now.isBefore(beginTime)) {
                        v.setDeadlineStatus("未开始");
                    } else if (now.isAfter(endTime)) {
                        v.setDeadlineStatus("已过期");
                    } else {
                        v.setDeadlineStatus("期限内");
                    }
                }
            });
            response = APIResponse.success(page);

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
                ScheduledJobInfo tempJob = this.getById(scheduledJobInfo.getId());
                if (tempJob != null) {
                    scheduledJobInfo.setStatus(tempJob.getStatus());
                }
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
            List<String> cronList = toCron(scheduledJobInfo.getTriggerConf());
            this.fillXxlJobInfo(jobInfo, scheduledJobInfo);
            String jobInfoStr = JSONObject.toJSONString(jobInfo);
            for (String cron : cronList) {
                XxlJobInfo tmpJobInfo = JSONObject.parseObject(jobInfoStr, XxlJobInfo.class);
                tmpJobInfo.setScheduleConf(cron);
                APIResponse<String> resp = xxlJobAgencyService.addAndUpdate(tmpJobInfo);// TODO??????????????????????
                if (!ResponseCode.SUCCESS.getCode().equals(resp.getCode())) {
                    throw new CommonException("平台任务新增或更新失败！" + resp.getMsg());
                }
            }
            response = APIResponse.success();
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
//        jobInfo.setScheduleConf(scheduledJobInfo.getCron()); // TODO 引自把TriggerConf对象转换为CRON

        return jobInfo;
    }

    private List<String> toCron(TriggerConf triggerConf) {
        List<String> cronList = new ArrayList<>();
        CronDefinition cronDef = CronDefinitionBuilder.instanceDefinitionFor(CronType.QUARTZ);
        if (TriggerType.DAY == triggerConf.getTriggerType()) {
            List<DayTriggerTime> dayTimes = triggerConf.getDayTimes();
            for (DayTriggerTime dayTime : dayTimes) {
                if (StrUtil.isNotEmpty(dayTime.getTime())) {
                    String time = dayTime.getTime();
                    String[] timeSplit = time.split(":");
                    int hour = Integer.parseInt(timeSplit[0]);
                    int minute = Integer.parseInt(timeSplit[1]);
                    int second = Integer.parseInt(timeSplit[2]);
                    Cron cron = CronBuilder.cron(cronDef)
                            .withYear(always())   // 每年
                            .withMonth(always())  // 每月
                            .withDoM(always())
//                            .withDoM(always())
                            .withDoW(questionMark()) // 忽略星期
                            .withHour(on(hour))
                            .withMinute(on(minute))
                            .withSecond(on(second))
                            .instance();
                    cronList.add(cron.asString());
                }
            }
        } else if (TriggerType.WEEK == triggerConf.getTriggerType()) {
            List<WeekTriggerTime> weekTimes = triggerConf.getWeekTimes();
            for (WeekTriggerTime weekTime : weekTimes) {
                if (StrUtil.isNotEmpty(weekTime.getTime())) {
                    String time = weekTime.getTime();
                    String[] timeSplit = time.split(":");
                    int hour = Integer.parseInt(timeSplit[0]);
                    int minute = Integer.parseInt(timeSplit[1]);
                    int second = Integer.parseInt(timeSplit[2]);
                    WeekType week = weekTime.getWeek();
                    Cron cron = CronBuilder.cron(cronDef)
                            .withYear(always())   // 每年
                            .withMonth(always())  // 每月
                            .withDoM(questionMark())
                            .withDoW(on(week.getValue() + 1))
                            .withHour(on(hour))
                            .withMinute(on(minute))
                            .withSecond(on(second))
                            .instance();
                    cronList.add(cron.asString());
                }
            }
        } else if (TriggerType.MONTH == triggerConf.getTriggerType()) {
            MonthTriggerTimeWrapper monthTimeWrapper = triggerConf.getMonthTimeWrapper();
            if (monthTimeWrapper.isFirstWorkDay()) {
                BaseTriggerTime firstWorkDayTime = monthTimeWrapper.getFirstWorkDayTime();
                if (firstWorkDayTime != null) {
                    String time = firstWorkDayTime.getTime();
                    String[] timeSplit = time.split(":");
                    int hour = Integer.parseInt(timeSplit[0]);
                    int minute = Integer.parseInt(timeSplit[1]);
                    int second = Integer.parseInt(timeSplit[2]);
                    Cron cron = CronBuilder.cron(cronDef)
                            .withYear(always())   // 每年
                            .withMonth(always())  // 每月
                            .withDoM(on(1, SpecialChar.W))
                            .withDoW(questionMark())
                            .withHour(on(hour))
                            .withMinute(on(minute))
                            .withSecond(on(second))
                            .instance();
                    cronList.add(cron.asString());
                }

            }
            if (monthTimeWrapper.isLastWorkDay()) {
                BaseTriggerTime lastWorkDayTime = monthTimeWrapper.getLastWorkDayTime();
                if (lastWorkDayTime != null) {
                    String time = lastWorkDayTime.getTime();
                    String[] timeSplit = time.split(":");
                    int hour = Integer.parseInt(timeSplit[0]);
                    int minute = Integer.parseInt(timeSplit[1]);
                    int second = Integer.parseInt(timeSplit[2]);
                    Cron cron = CronBuilder.cron(cronDef)
                            .withYear(always())   // 每年
                            .withMonth(always())  // 每月
                            .withDoM(on(SpecialChar.LW))
                            .withDoW(questionMark())
                            .withHour(on(hour))
                            .withMinute(on(minute))
                            .withSecond(on(second))
                            .instance();
                    cronList.add(cron.asString());
                }
            }
            if (monthTimeWrapper.isLastDay()) {
                BaseTriggerTime lastDayTime = monthTimeWrapper.getLastDayTime();
                if (lastDayTime != null) {
                    String time = lastDayTime.getTime();
                    String[] timeSplit = time.split(":");
                    int hour = Integer.parseInt(timeSplit[0]);
                    int minute = Integer.parseInt(timeSplit[1]);
                    int second = Integer.parseInt(timeSplit[2]);
                    Cron cron = CronBuilder.cron(cronDef)
                            .withYear(always())   // 每年
                            .withMonth(always())  // 每月
                            .withDoM(on(SpecialChar.L))
                            .withDoW(questionMark())
                            .withHour(on(hour))
                            .withMinute(on(minute))
                            .withSecond(on(second))
                            .instance();
                    cronList.add(cron.asString());
                }
            }
            if (monthTimeWrapper.isSpecial()) {
                List<MonthTriggerTime> monthTimes = monthTimeWrapper.getMonthTimes();
                if (monthTimes != null) {
                    for (MonthTriggerTime monthTime : monthTimes) {
                        String time = monthTime.getTime();
                        String[] timeSplit = time.split(":");
                        int hour = Integer.parseInt(timeSplit[0]);
                        int minute = Integer.parseInt(timeSplit[1]);
                        int second = Integer.parseInt(timeSplit[2]);
                        Cron cron = CronBuilder.cron(cronDef)
                                .withYear(always())   // 每年
                                .withMonth(always())  // 每月
                                .withDoM(on(monthTime.getDay()))
                                .withDoW(questionMark())
                                .withHour(on(hour))
                                .withMinute(on(minute))
                                .withSecond(on(second))
                                .instance();
                        cronList.add(cron.asString());
                    }
                }
            }
        } else if (TriggerType.SPECIAL == triggerConf.getTriggerType()) {
            List<SpecialTriggerTime> specialTimes = triggerConf.getSpecialTimes();
            if (specialTimes != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                for (SpecialTriggerTime specialTime : specialTimes) {
                    String dateTimeStr = specialTime.getDateTime();
                    if (StrUtil.isNotEmpty(dateTimeStr)) {
                        LocalDateTime localDateTime = LocalDateTime.parse(dateTimeStr, formatter);
                        Cron cron = CronBuilder.cron(cronDef)
                                .withYear(on(localDateTime.getYear()))   // 每年
                                .withMonth(on(localDateTime.getMonthValue()))  // 每月
                                .withDoM(on(localDateTime.getDayOfMonth()))
                                .withDoW(questionMark())
                                .withHour(on(localDateTime.getHour()))
                                .withMinute(on(localDateTime.getMinute()))
                                .withSecond(on(localDateTime.getSecond()))
                                .instance();
                        cronList.add(cron.asString());
                    }
                }
            }
        } else {
            throw new CommonException("参数错误！");
        }
        return cronList;
    }

    public static void main(String[] args) {
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
//        LocalDateTime beginTime = LocalDateTime.parse("2025-04-18 22:22:22", formatter);
//        System.out.println(beginTime.getYear());
//        System.out.println(beginTime.getMonthValue());
//        System.out.println(beginTime.getDayOfMonth());
//        System.out.println(beginTime.getHour());
//        System.out.println(beginTime.getMinute());
//        System.out.println(beginTime.getSecond());

        String json = """
                 {
                    "triggerType": "WEEK",
                    "dayTimes": [
                      {
                        "time": "10:35:00"
                      }
                    ],
                    "weekTimes": [
                      {
                        "time": "16:03:00",
                        "week": "Mon"
                      }
                    ],
                    "monthTimeWrapper": {
                      "monthTimes": [
                        {
                          "time": "00:00:00",
                          "day": 1
                        }
                      ],
                      "firstWorkDayTime": {
                        "time": "00:00:00"
                      },
                      "lastWorkDayTime": {
                        "time": "00:00:00"
                      },
                      "lastDayTime": {
                        "time": "00:00:00"
                      },
                      "special": false,
                      "lastWorkDay": false,
                      "lastDay": false,
                      "firstWorkDay": false
                    },
                    "specialTimes": [
                      {}
                    ],
                    "beginTime": "2025-04-28",
                    "endTime": "2025-05-31"
                  }
                """;
        TriggerConf triggerConf = JSON.parseObject(json, TriggerConf.class);
        List<String> crons = new ScheduledJobInfoServiceImpl().toCron(triggerConf);
        for (String cron : crons) {
            System.out.println(cron);

        }
        System.out.println(crons);
    }

    public boolean check(ScheduledJobInfo scheduledJobInfo) {
        if (StrUtil.isEmpty(scheduledJobInfo.getName())) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getPromt())) {
            return false;
        }
        if (StrUtil.isEmpty(scheduledJobInfo.getAgentCode())) {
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
                ScheduledJobInfo scheduledJobInfo = this.getById(id);
                if (scheduledJobInfo != null) {
                    List<XxlJobInfo> list = xxlJobAgencyService.list(scheduledGroup, -1, "", "", "", scheduledJobInfo.getId());
                    if (ObjectUtil.isNotEmpty(list)) {
                        for (XxlJobInfo xxlJobInfo : list) {
                            ReturnT<String> removeResp = xxlJobAgencyService.remove(xxlJobInfo.getId());
//                            if(ReturnT.SUCCESS_CODE != removeResp.getCode()){
//                                throw new CommonException("平台任务删除失败！");
//                            }
                        }
                    }

                    boolean flag = this.removeById(id);
                    if(flag){
                        response=APIResponse.success(0,"删除成功!");
                    }else {
                        response=APIResponse.failure(1,"删除失败!");
                    }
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
    public APIResponse<Object> start(String id) {
        ScheduledJobInfo scheduledJobInfo = this.getById(id);
        if (scheduledJobInfo == null) {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), "无此id的任务！");
        }
        List<XxlJobInfo> list = xxlJobAgencyService.list(scheduledGroup, -1, "", "", "", scheduledJobInfo.getId());
        if (ObjectUtil.isNotEmpty(list)) {
            for (XxlJobInfo xxlJobInfo : list) {
                APIResponse<Object> response = toAPIResponse(xxlJobAgencyService.start(xxlJobInfo.getId()));
                if (!Objects.equals(ResponseCode.SUCCESS.getCode(), response.getCode())) {
                    throw new CommonException("启用失败！");
                }
            }
        }
        scheduledJobInfo.setStatus(true);
        this.updateById(scheduledJobInfo);
//        return toAPIResponse(xxlJobAgencyService.start(id));
        return APIResponse.success();
    }

    @Override
    public APIResponse<Object> stop(String id) {
        ScheduledJobInfo scheduledJobInfo = this.getById(id);
        if (scheduledJobInfo == null) {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), "无此id的任务！");
        }
        List<XxlJobInfo> list = xxlJobAgencyService.list(scheduledGroup, -1, "", "", "", scheduledJobInfo.getId());
        if (ObjectUtil.isNotEmpty(list)) {
            for (XxlJobInfo xxlJobInfo : list) {
                APIResponse<Object> response = toAPIResponse(xxlJobAgencyService.stop(xxlJobInfo.getId()));
                if (!Objects.equals(ResponseCode.SUCCESS.getCode(), response.getCode())) {
                    throw new CommonException("停用失败！");
                }
            }
        }
        scheduledJobInfo.setStatus(false);
        this.updateById(scheduledJobInfo);
//        return toAPIResponse(xxlJobAgencyService.stop(id));
        return APIResponse.success();
    }

    @Override
    public APIResponse<Object> trigger(int jobId, String executorParam, String addressList) {
        return toAPIResponse(xxlJobAgencyService.trigger(jobId, executorParam, addressList));
    }


    public APIResponse<Object> executeTask(String id) {
        System.out.println("-----executeTask-----------------------");
//        AIAgent aiAgent = (AIAgent) DigitalTwinManager.getInstance().getEntity("AIAgent");
//        aiAgent.executeTask("你好", "admin", "admin");
        ScheduledJobInfo scheduledJobInfo = this.getById(id);
        if (scheduledJobInfo == null) {
            return APIResponse.failure(ResponseCode.FAILED.getCode(), "无此id的任务！");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("task", scheduledJobInfo.getPromt());
        params.put("userId", scheduledJobInfo.getCreatorId());
        params.put("sessionId", IdUtil.simpleUUID());
        params.put("abilityCode", "17060192942944");
        params.put("entityCode", scheduledJobInfo.getAgentCode());
        Object o = null;
        try {
            String post = HttpUtil.post("http://localhost:" + serverPort + "/kunlun/dt/api/entity/AIAgent/Services/executeTask", JSONUtil.toJsonStr(params));
            System.out.println("------调用大模型结果--------------" + post);
//            o = digitalTwinApiService.invokeDigitalTwinService(params, "AIAgent", "executeTask", "text/plain", response);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new CommonException("调用大模型失败！");
        }

//        KVCollection params = new KVCollection();
//        params.put("task", new BasicString(scheduledJobInfo.getPromt()));
//        params.put("userId", new BasicString(scheduledJobInfo.getCreatorId()));
//        params.put("sessionId", new BasicString(IdUtil.simpleUUID()));
//        params.put("abilityCode", new BasicString("17060192942944"));
//        params.put("entityCode", new BasicString(scheduledJobInfo.getAgentCode()));
//        Object o = null;
//        String twinCode = "AIAgent";
//        String serviceCode = "executeTask";
//        ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
//                .abilityCode(params.getStringValue("abilityCode"))
//                .twinCode(twinCode)
//                .serviceCode(serviceCode)
//                .build());
//        try {
//            DigitalTwinManager.getInstance().getEntity(twinCode).executeService(serviceCode, params);
//        } catch (Exception e) {
//            log.error(e.getMessage());
//            throw new CommonException("调用大模型失败！");
//        } finally {
//            ThreadLocalUtil.clear();
//        }

        return APIResponse.success(o);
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