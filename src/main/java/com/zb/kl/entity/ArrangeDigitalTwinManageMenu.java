package com.zb.kl.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 孪生体编排表对象
 * </p>
 *
 * @author gxc
 * @since 2024-01-18 14:44:19
 */
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
@TableName("arrange_digital_twin_manage_menu")
@ApiModel(value = "孪生体编排表对象", description = "孪生体编排表对象")
public class ArrangeDigitalTwinManageMenu implements Serializable {
    @Serial
    private static final long serialVersionUID = 1339071987837207781L;
    /**
     * 主键id
    */
    
    @ApiModelProperty("主键id")
    @TableId("id")
    private String id;

    /**
     * 孪生体定义id
    */
    
    @ApiModelProperty("孪生体定义id")
    @TableField("twin_id")
    private String twinId;


    /**
     * 能力中心id
     */

    @ApiModelProperty("能力中心id")
    @TableField("ability_id")
    private String abilityCode;
}
