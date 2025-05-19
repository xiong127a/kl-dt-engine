package com.xxl.job.schedule.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.xxl.job.schedule.model.TriggerConf;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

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
@TableName(value = "scheduled_job_info", autoResultMap = true)
@Schema(title = "定时任务信息对象", description = "定时任务信息对象")
public class ScheduledJobInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
    */
    
    @Schema(description = "主键id")
    @TableField("id")
    private String id;

    /**
     * 工作名称
    */
    
    @Schema(description = "工作名称")
    @TableField("name")
    private String name;

    /**
     * 提示词
    */
    
    @Schema(description = "提示词")
    @TableField("promt")
    private String promt;

    /**
     * 智能体id
    */
    
    @Schema(description = "智能体code")
    @TableField("agent_code")
    private String agentCode;

    /**
     * 智能体名称
    */

    @Schema(description = "智能体名称")
    @TableField("agent_name")
    private String agentName;

    /**
     * 触发类型（day:日, week:周, month:月, year:年）
    */
    
    @Schema(description = "触发配置（JSON）")
    @TableField(value = "trigger_conf", typeHandler = JacksonTypeHandler.class)
    private TriggerConf triggerConf;

    /**
     * 执行状态（1：启动，0：停止）
    */
    
    @Schema(description = "执行状态（1：启动，0：停止）")
    @TableField("status")
    private Boolean status = false;

    /**
     * 创建者id
    */
    
    @Schema(description = "创建者id")
    @TableField("creator_id")
    private String creatorId;

    /**
     * 更新者id
    */
    
    @Schema(description = "更新者id")
    @TableField("updater_id")
    private String updaterId;

    /**
     * 创建时间
    */
    
    @Schema(description = "创建时间")
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
    */
    
    @Schema(description = "更新时间")
    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableField(exist = false)
    @Schema(description = "执行期限")
    private String deadlineStatus;
}