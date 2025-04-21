package com.xxl.job.schedule.controller;


import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xxl.job.admin.controller.annotation.PermissionLimit;
import com.xxl.job.admin.controller.interceptor.PermissionInterceptor;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.admin.core.model.XxlJobUser;
import com.xxl.job.admin.core.thread.JobScheduleHelper;
import com.xxl.job.admin.core.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.util.DateUtil;
import com.xxl.job.schedule.service.impl.XxlJobAgencyService;
import com.zb.kl.common.PageInfo;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.vo.ScheduledJobInfoVo;
import com.xxl.job.schedule.service.IScheduledJobInfoService;
import com.zb.kl.common.APIResponse;
import com.zb.kl.common.ResponseCode;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 定时任务信息控制器
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@Slf4j
@Api(value = "定时任务",tags = "定时任务")
@RestController
@RequestMapping("/scheduledJobInfo")
public class ScheduledJobInfoController {

    @Resource
    private IScheduledJobInfoService scheduledJobInfoService;

    private final ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());

    @ApiOperation(value = "列表（分页）",notes = "定时任务信息的分页查询列表")
    @GetMapping(value = "/page")
    public APIResponse<IPage<ScheduledJobInfo>> page(String search, String userId, Long current, Long size){
        log.info("ScheduledJobInfoController.page:定时任务信息的分页查询列表请求参数为::search:{}, userId:{}, current:{}, size:{}", search, userId, current, size);
        APIResponse<IPage<ScheduledJobInfo>> response = new APIResponse<>();
        response = scheduledJobInfoService.getScheduledJobInfoPageList(search, userId, current, size);
        log.info("ScheduledJobInfoController.page:定时任务信息的分页查询列表响应结果为:{}", JSONObject.toJSONString(response));
        return response;
    }

    @ApiOperation(value = "列表",notes = "定时任务信息的查询列表")
    @GetMapping(value = "/list")
    public APIResponse<List<ScheduledJobInfo>> list(ScheduledJobInfo scheduledJobInfo){
        log.info("ScheduledJobInfoController.list:定时任务信息的查询列表请求参数为:{}", JSONObject.toJSONString(scheduledJobInfo));
        APIResponse<List<ScheduledJobInfo>> response = new APIResponse<>();
        response = scheduledJobInfoService.getScheduledJobInfoList(scheduledJobInfo);
        log.info("ScheduledJobInfoController.list:定时任务信息的查询列表响应结果为:{}", JSONObject.toJSONString(response));
        return response;
    }

    @ApiOperation(value = "详情（ById）",notes = "根据id查询定时任务信息的详情")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "主键id",dataType = "String",required = true,example = "11")
    })
    @GetMapping(value = "/detailById")
    public APIResponse<ScheduledJobInfo> detailById(String id){
        log.info("ScheduledJobInfoController.detailById:根据id查询定时任务信息的详情的请求参数id为:{}", id);
        APIResponse<ScheduledJobInfo> response = new APIResponse<>();
        response = scheduledJobInfoService.getScheduledJobInfoDetailById(id);
        log.info("ScheduledJobInfoController.detailById:根据id查询定时任务信息的详情的响应结果为:{}", JSONObject.toJSONString(response));
        return response;
    }

    @ApiOperation(value = "保存或更新",notes = "定时任务信息的保存或更新接口")
    @PostMapping(value = "/saveOrUpdate")
    public APIResponse<Object> saveOrUpdate(@RequestBody ScheduledJobInfo scheduledJobInfo){
        log.info("ScheduledJobInfoController.saveOrUpdate:定时任务信息的新增或者保存接口请求参数为:{}", JSONObject.toJSONString(scheduledJobInfo));
        APIResponse<Object> response = new APIResponse<>();
        response = scheduledJobInfoService.saveOrUpdateScheduledJobInfo(scheduledJobInfo);
        log.info("ScheduledJobInfoController.saveOrUpdate:定时任务信息的新增或者保存接口响应结果为:{}", JSONObject.toJSONString(response));
        return response;
    }

    @ApiOperation(value = "删除",notes = "定时任务信息的删除接口")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "主键id",dataType = "String",required = true,example = "10")
    })
    @GetMapping(value = "/delete")
    public APIResponse<Object> delete(String id){
        log.info("ScheduledJobInfoController.delete:定时任务信息的删除接口请求参数为:{}", id);
        APIResponse<Object> response = new APIResponse<>();
        response = scheduledJobInfoService.deleteScheduledJobInfo(id);
        log.info("ScheduledJobInfoController.delete:定时任务信息的删除接口响应结果为:{}", JSONObject.toJSONString(response));
        return response;
    }

    @ApiOperation(value = "停用",notes = "停用")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "定时任务id",dataType = "String",required = true,example = "10")
    })
    @PostMapping("/stop")
    @ResponseBody
    public APIResponse<Object> pause(@RequestParam("id") String id) {
        return scheduledJobInfoService.stop(id);
    }

    @ApiOperation(value = "启用",notes = "启用")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "定时任务id",dataType = "String",required = true,example = "10")
    })
    @PostMapping("/start")
    @ResponseBody
    public APIResponse<Object> start(@RequestParam("id") String id) {
        return scheduledJobInfoService.start(id);
    }

    @PostMapping("/trigger")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "定时任务id",dataType = "String",required = true,example = "10")
    })
    @ResponseBody
    public APIResponse<Object> triggerJob(@RequestParam("id") int id,
                                      @RequestParam("executorParam") String executorParam,
                                      @RequestParam("addressList") String addressList) {

        // trigger
        return scheduledJobInfoService.trigger(id, executorParam, addressList);
    }

//    @Resource
//    private DigitalTwinEntityMapper digitalTwinEntityMapper = SpringContextUtil.getBean(DigitalTwinEntityMapper.class);

    @ApiOperation(value = "执行一次",notes = "执行一次当前工作任务")
    @ApiImplicitParams({
            @ApiImplicitParam(paramType = "query",name = "id",value = "定时任务id",dataType = "String",required = true,example = "909d414d0ed54397801aebb7992f0c90")
    })
    @PostMapping("/executeTask")
    @ResponseBody
    public APIResponse<Object> executeTask(@RequestParam("id") String id) {
//        DigitalTwinEntity s = digitalTwinEntityMapper.queryEntityByCode("s");
        return scheduledJobInfoService.executeTask(id);
//        return APIResponse.success( digitalTwinEntityMapper.queryEntityByCode(id));
    }

    @GetMapping("/nextTriggerTime")
    @ResponseBody
    public APIResponse<List<String>> nextTriggerTime(@RequestParam("scheduleType") String scheduleType,
                                                 @RequestParam("scheduleConf") String scheduleConf) {

        XxlJobInfo paramXxlJobInfo = new XxlJobInfo();
        paramXxlJobInfo.setScheduleType(scheduleType);
        paramXxlJobInfo.setScheduleConf(scheduleConf);

        List<String> result = new ArrayList<>();
        try {
            Date lastTime = new Date();
            for (int i = 0; i < 5; i++) {
                lastTime = JobScheduleHelper.generateNextValidTime(paramXxlJobInfo, lastTime);
                if (lastTime != null) {
                    result.add(DateUtil.formatDateTime(lastTime));
                } else {
                    break;
                }
            }
        } catch (Exception e) {
            log.error("nextTriggerTime error. scheduleType = {}, scheduleConf= {}", scheduleType, scheduleConf, e);
            return APIResponse.failure(ResponseCode.FAILED.getCode(), (I18nUtil.getString("schedule_type")+I18nUtil.getString("system_unvalid")) + e.getMessage());
        }
        return APIResponse.success(result);

    }

//    @GetMapping(value = "/connect", produces = "text/event-stream")
//    public Flux<String> getRealtimeStockPrices() {
//        Sinks.Many<String> stockPriceSink = Sinks.many().unicast().onBackpressureBuffer();
////        Sinks.Many<String> stockPriceSink = Sinks.many().replay().latest();
//
//        threadPoolExecutor.submit(() -> {
//            for (int i = 0; i < 5; i++) {
//                stockPriceSink.tryEmitNext("哈哈\\n");
//                try {
//                    Thread.sleep(3000);
//                } catch (InterruptedException e) {
//                    e.printStackTrace();
//                }
//                if (i == 4) {
//                    stockPriceSink.tryEmitComplete();
//                }
//            }
//        });
//
//        return stockPriceSink.asFlux();
//        // 订阅Sink，获取实时数据流
//    }
}
