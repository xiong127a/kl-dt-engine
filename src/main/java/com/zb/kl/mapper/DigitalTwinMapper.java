package com.zb.kl.mapper;

import java.util.List;

/**
 *
 */
public interface DigitalTwinMapper {

    /**
     * 通过twin尖查询已上线的数字线程code
     * @param twinCode
     */
    List<Long> getRunningProcessCodeByTwinCode(String twinCode);

}