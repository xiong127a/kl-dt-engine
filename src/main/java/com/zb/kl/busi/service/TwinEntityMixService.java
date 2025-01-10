package com.zb.kl.busi.service;

import com.zb.kl.entity.EntityEndMix;
import com.zb.kl.entity.EntityStartMix;

/**
 * @date 2024/12/25 17:05
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface TwinEntityMixService {
    EntityStartMix buildWaitMixEntity(String primaryEntityCode, String secondaryEntityCode) throws Exception;

    void mixEntity(EntityEndMix entityEndMix) throws Exception;

    boolean verifyEntityCode(String entityCode);

    void splitEntity(String entityId);
}
