package com.xxl.job.schedule.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-18
 */
@Setter
@Getter
public class MonthTriggerTimeWrapper {

    private boolean isSpecial;
    private List<MonthTriggerTime> monthTimes;
    private boolean isFirstWorkDay;
    private BaseTriggerTime firstWorkDayTime;
    private boolean isLastWorkDay;
    private BaseTriggerTime lastWorkDayTime;
    private boolean isLastDay;
    private BaseTriggerTime lastDayTime;
}
