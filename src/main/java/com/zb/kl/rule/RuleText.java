package com.zb.kl.rule;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 规则文本信息
 * @TableName rule_text
 */
@TableName(value = "rule_text")
@Data
public class RuleText implements Serializable {
    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
    /**
     * 主键
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 更新时间
     */
    private Date updateTime;
    /**
     * 创建人
     */
    private String operator;
    /**
     * 规则id
     */
    private String serviceId;
    /**
     * 左侧表达式,如:(a<加>b<加>c)<乘>10
     */
    private String leftExpression;
    /**
     * 表达式连接符,如:=、>、<、>=、<= 等
     */
    private String conditionType;
    /**
     * 右侧表达式,如:(d<加>e)<乘>c
     */
    private String rightExpression;
    /**
     * 表达式顺序,1、2、3
     */
    private Integer expressionOrder;
    /**
     * 表达式关联关系:0-且;1-或
     */
    private String relation;
    /**
     * 条件、结果项:条件-LHS,结果-RHS
     */
    private String itemRange;
}