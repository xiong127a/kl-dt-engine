package com.zb.kl.busi.service;

import com.zb.kl.kldtskeleton.entity.FullTwinDefinition;

/**
 * @date 2024/7/31 15:08
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface FullTwinDefinitionService {
    void save(FullTwinDefinition fullTwinDefinition);

    void removeByTwinIdAndType(String twinId, Integer type);

    FullTwinDefinition selectByTwinIdAndType(String twinId, Integer type);
}
