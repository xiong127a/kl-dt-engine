package com.xxl.job.schedule.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xxl.job.schedule.entity.ScheduledJobInfo;


/**
 * <p>
 * 定时任务信息 Mapper 接口
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@DS("schedule")
public interface ScheduledJobInfoMapper extends BaseMapper<ScheduledJobInfo>{

}