package com.xxl.job.schedule.model;

import lombok.Getter;
import lombok.Setter;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-18
 */
@Setter
@Getter
public class WeekTriggerTime extends BaseTriggerTime {

    private WeekType week;
}
