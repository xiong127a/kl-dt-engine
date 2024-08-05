package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtskeleton.mapper.DigitalTwinEntityMapper;
import com.zb.kl.kldtskeleton.utils.IgniteCacheUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * @date 2024/8/1 10:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Service
public class TwinEntityServiceImpl implements TwinEntityService {
    private final DigitalTwinEntityMapper digitalTwinEntityMapper;

    @Override
    public PageInfo<DigitalTwinEntity> findPage(TwinEntityQuery twinEntityQuery) {
        DigitalTwinEntity twinEntity = BeanUtil.copyProperties(twinEntityQuery, DigitalTwinEntity.class, "name", "arrangeTwinId", "twinId");
        twinEntity.setEntityName(twinEntityQuery.getName());
        if (StrUtil.isNotBlank(twinEntityQuery.getTwinId())) {
            twinEntity.setTwinId(twinEntityQuery.getTwinId() + "_");
        }

        Long pageNo = twinEntityQuery.getPageNo();
        Long pageSize = twinEntityQuery.getPageSize();
        List<DigitalTwinEntity> twinEntities = digitalTwinEntityMapper.page(twinEntity, (pageNo - 1) * pageSize, pageSize);
        long total = digitalTwinEntityMapper.total(twinEntity);
        long totalPage = BigDecimal.valueOf(total)
                .divide(BigDecimal.valueOf(pageSize), RoundingMode.UP)
                .longValue();

        return PageInfo.page(twinEntities, total, totalPage, pageNo, pageSize);
    }

    @Override
    public void deleteById(String id) {
        DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(id);

        String entityCode = twinEntity.getEntityCode();

        //remove already created entityCode of cache
        IgniteCacheUtil.delSetValue(Constant.DIGITAL_TWIN_ENTITY_CODE, entityCode);

        //remove dbEntityCode mapping entityCode relation
        IgniteCacheUtil.delKey(Constant.RELATION_ENTITY_MAPPING_PRE + entityCode);

        //remove entityDataId of cache
        IgniteCacheUtil.delKey(Constant.DIGITAL_TWIN_ENTITY_PRE + twinEntity.getAbilityCode() +
                ":" + twinEntity.getTwinName() + ":" + twinEntity.getEntityDataId());

        digitalTwinEntityMapper.deleteById(id);
    }
}
