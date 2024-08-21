package com.zb.kl.busi.service.impl;

import com.zb.kl.busi.service.FullTwinDefinitionService;
import com.zb.kl.kldtskeleton.entity.FullTwinDefinition;
import com.zb.kl.kldtskeleton.mapper.FullTwinDefinitionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * @date 2024/7/31 15:21
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Service
@Slf4j
public class FullTwinDefinitionServiceImpl implements FullTwinDefinitionService {
    private final FullTwinDefinitionMapper definitionMapper;

    @Override
    public void save(FullTwinDefinition fullTwinDefinition) {
        definitionMapper.save(fullTwinDefinition);
    }

    @Override
    public void removeByTwinIdAndType(String twinId, Integer type) {
        definitionMapper.removeByTwinIdAndType(twinId, type);
    }

    @Override
    public FullTwinDefinition selectByTwinIdAndType(String twinId, Integer type) {
        return definitionMapper.selectByTwinIdAndType(twinId, type);
    }
}
