package com.zb.kl.busi.service;

import com.zb.kl.kldtskeleton.entity.EntityStartMix;

/**
 * @date 2024/12/25 17:05
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface TwinEntityMixService {
    EntityStartMix buildWaitMixEntity(String primaryEntityCode, String secondaryEntityCode) throws Exception;
}
