package com.xxl.job.schedule.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import io.swagger.v3.oas.annotations.media.Schema; // 确保导入正确的包
import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * 定时任务信息 请求参数对象
 * </p>
 *
 * @author qianyue
 * @since 2025-04-14 11:38:36
 */
@Schema(title = "定时任务信息请求对象", description = "定时任务信息请求对象") // 替换 @ApiModel 为 @Schema
@Data
public class ScheduledJobInfoVo extends ScheduledJobInfo implements Serializable {

    @TableField(exist = false)
    @Schema(description = "当前页数")
    private Long current;

    @TableField(exist = false)
    @Schema(description = "每页显示条数")
    private Long size;

    @TableField(exist = false)
    @Schema(description = "搜索关键词")
    private String search;
}
