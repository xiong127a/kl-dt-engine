package com.zb.kl.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zb.kl.entity.DynamicCreationTableInfo;

/**
 * @date 2025/2/27 11:29
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@DS("igniteBuilder")
public interface DynamicCreationTableInfoMapper extends BaseMapper<DynamicCreationTableInfo> {
}
