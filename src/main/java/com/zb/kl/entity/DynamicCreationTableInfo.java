package com.zb.kl.entity;

import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @date 2025/2/27 11:27
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Builder
@Data
public class DynamicCreationTableInfo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2227740564676618706L;

    private String id;
    private String tableName;
    private Date createTime;
    private Date updateTime;
}
