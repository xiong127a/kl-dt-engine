package com.xxl.job.schedule.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.apache.ignite.internal.util.typedef.internal.S;

import java.io.Serializable;



/**
 * <p>
 * 定时任务信息 请求参数对象
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@ApiModel(value = "定时任务信息请求对象",description = "定时任务信息请求对象")
@Data
public class ScheduledJobInfoVo extends ScheduledJobInfo implements Serializable {

    @TableField(exist = false)
    @ApiModelProperty("当前页数")
    private Long current;

    @TableField(exist = false)
    @ApiModelProperty("每页显示条数")
    private Long size;

    @TableField(exist = false)
    @ApiModelProperty("搜索关键词")
    private String search;

}
