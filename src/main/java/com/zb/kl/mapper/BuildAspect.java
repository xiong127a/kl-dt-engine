package com.zb.kl.mapper;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @date 2024/7/11 11:09
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@TableName("builder_aspect")
@Data
public class BuildAspect {
    private String id;

    private String code;

    private String data;
}

