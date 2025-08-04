package com.zb.kl.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(title = "分身机状态信息对象", description = "分身机状态信息对象")
public class WorkPCStatusVo {
    /**
     * 锁定分身机的用户名。（为空说明分身机没有被锁定）
     */
    @Schema(description = "锁定分身机的用户名。（为空说明分身机没有被锁定）")
    private String username;

    @Schema(description = "分身机是否被锁定：true-锁定，false-没有被锁定。" +
            "当分身机被锁定时 查看锁定分身机的username 是否为当前用户，如果是当前用户 则可以给当前分身机分配操作任务")
    private boolean isLocked;

    @Schema(description = "分身机上次被锁定的时间戳" +
            "当值是0时说明该分身机已经解除占用了，该值仅供服务端使用 前端请用isLocked+username 来获取分身机是否被占用以及被哪个用户占用")
    private LocalDateTime lockTime = null;

    public WorkPCStatusVo() {
        this.isLocked = false;
        this.username = "";
    }
}
