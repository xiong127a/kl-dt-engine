package com.xxl.job.schedule.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 触发配置
 *
 * @author qianyue
 * @since 2025-04-18
 */
@Setter
@Getter
@Schema(title = "触发配置", description = "触发配置")
public class TriggerConf {

    /**
     * 触发类型（DAY:日, WEEK:周, :月, year:年, ）
     */
    @Schema(description = "执行状态（1：启动，0：停止）")
    private TriggerType triggerType;

    private List<DayTriggerTime> dayTimes;
    List<WeekTriggerTime> weekTimes;
    MonthTriggerTimeWrapper monthTimeWrapper;
    List<SpecialTriggerTime> specialTimes;

    private String beginTime;
    private String endTime;
}
