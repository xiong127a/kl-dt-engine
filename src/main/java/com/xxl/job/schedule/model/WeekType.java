package com.xxl.job.schedule.model;

import lombok.Getter;

/**
 * .
 *
 * @author qianyue
 * @since 2025-04-18
 */
@Getter
public enum WeekType {

    Mon(1),
    Tue(2),
    Wed(3),
    Thu(4),
    Fri(5),
    Sat(6),
    Sun(0);

    private final Integer value;

    WeekType(Integer value) {
        this.value = value;
    }

}
