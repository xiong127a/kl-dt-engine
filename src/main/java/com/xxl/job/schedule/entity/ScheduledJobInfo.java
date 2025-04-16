package com.xxl.job.schedule.entity;

import cn.afterturn.easypoi.excel.annotation.Excel;
import cn.afterturn.easypoi.excel.annotation.ExcelIgnore;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import java.util.*;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 定时任务信息对象
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@Data
@TableName("scheduled_job_info")
@ApiModel(value = "定时任务信息对象", description = "定时任务信息对象")
public class ScheduledJobInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
    */
    
    @ApiModelProperty("主键id")
    @TableField("id")
    private String id;

    /**
     * 工作名称
    */
    
    @ApiModelProperty("工作名称")
    @TableField("name")
    private String name;

    /**
     * 提示词
    */
    
    @ApiModelProperty("提示词")
    @TableField("promt")
    private String promt;

    /**
     * 智能体id
    */
    
    @ApiModelProperty("智能体id")
    @TableField("agent_id")
    private String agentId;

    /**
     * 智能体名称
    */
    
    @ApiModelProperty("智能体名称")
    @TableField("agent_name")
    private String agentName;

    /**
     * 触发开始时间
    */
    
    @ApiModelProperty("触发开始时间")
    @TableField("trigger_begin_time")
    private LocalDateTime triggerBeginTime;

    /**
     * 触发结束时间
    */
    
    @ApiModelProperty("触发结束时间")
    @TableField("trigger_end_time")
    private LocalDateTime triggerEndTime;

    /**
     * CRON表达式
     */

    @ApiModelProperty("Cron 表达式")
    @TableField("cron")
    private String cron;

    /**
     * 触发类型（day:日, week:周, month:月, year:年）
    */
    
    @ApiModelProperty("触发类型（day:日, week:周, month:月, year:年）")
    @TableField("trigger_type")
    private String triggerType;

    /**
     * 触发时间JSON
    */
    
    @ApiModelProperty("触发时间JSON")
    @TableField("trigger_time_json")
    private String triggerTimeJson;

    /**
     * 执行状态（1：启动，0：停止）
    */
    
    @ApiModelProperty("执行状态（1：启动，0：停止）")
    @TableField("status")
    private Boolean status;

    /**
     * 创建者id
    */
    
    @ApiModelProperty("创建者id")
    @TableField("creator_id")
    private String creatorId;

    /**
     * 更新者id
    */
    
    @ApiModelProperty("更新者id")
    @TableField("updater_id")
    private String updaterId;

    /**
     * 创建时间
    */
    
    @ApiModelProperty("创建时间")
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
    */
    
    @ApiModelProperty("更新时间")
    @TableField("update_time")
    private LocalDateTime updateTime;


}