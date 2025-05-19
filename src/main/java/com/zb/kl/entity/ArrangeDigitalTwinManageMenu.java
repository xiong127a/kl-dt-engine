package com.zb.kl.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(title = "孪生体编排表对象", description = "孪生体编排表对象")
public class ArrangeDigitalTwinManageMenu implements Serializable {
    @Serial
    private static final long serialVersionUID = 1339071987837207781L;

    /**
     * 主键id
     */
    @Schema(description = "主键id")
    @TableId("id")
    private String id;

    /**
     * 孪生体定义id
     */
    @Schema(description = "孪生体定义id")
    @TableField("twin_id")
    private String twinId;

    /**
     * 能力中心id
     */
    @Schema(description = "能力中心id")
    @TableField("ability_id")
    private String abilityCode;
}
