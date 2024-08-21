package com.zb.kl.busi.service;

import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;

import java.util.List;

/**
 * @date 2024/8/1 10:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface TwinEntityService {
    PageInfo<DigitalTwinEntity> findPage(TwinEntityQuery twinEntityQuery);

    void deleteById(String id);

    Long countTwinEntity(List<String> arrangeTwinIdList);
}
