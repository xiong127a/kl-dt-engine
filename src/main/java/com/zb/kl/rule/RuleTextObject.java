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
 * 规则文本数据项
 * @TableName rule_text_object
 */
@TableName(value = "rule_text_object")
@Data
public class RuleTextObject implements Serializable {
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
     * 规则id,rule表主键id
     */
    private String serviceId;
    /**
     * 规则条目id,rule_text表主键id
     */
    private Long ruleTextId;
    /**
     * 孪生体名字
     */
    private String twinName;
    /**
     * 属性面
     */
    private String propertyName;
    /**
     * 属性
     */
    private String aspectPropName;
    /**
     * 对象类型,String、Double、Date等
     */
    private String objectType;
    /**
     * 生效状态:0-失效;1-生效
     */
    private Integer status;

    /**
     * 日期展示格式化标准
     */
    private String dateShowFormat;

    /**
     * 条件、结果项:条件-LHS,结果-RHS
     */
    private String itemRange;
}