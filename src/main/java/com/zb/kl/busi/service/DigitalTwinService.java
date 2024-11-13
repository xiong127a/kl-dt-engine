package com.zb.kl.busi.service;

import java.util.List;

/**
 * @date 2024/1/24 16:20
 * @author chenghuikang
 * @version 1.0
 * @description 孪生体服务
 **/
public interface DigitalTwinService {
    /**
     * @param twinCode 孪生体编码
     * @return
     * @throws Exception
     */
    void createDigitalTwin(String twinCode) throws Exception;

    /**
     * @param twinCode
     * @throws Exception
     */
    void destroyDigitalTwin(String twinCode) throws Exception;

    /**
     * 孪生体更新时,根据孪生体定义信息,创建孪生体
     *
     * @param twinCodes
     * @throws Exception
     */
    void preCreateDigitalTwin(List<String> twinCodes) throws Exception;

    /**
     * 孪生体更新时,将新建出来的孪生体替换到真正运行的孪生体管理器中
     *
     * @param twinCodes
     * @throws Exception
     */
    void activeDigitalTwin(List<String> twinCodes) throws Exception;

    void rollbackDigitalTwin(List<String> twinCodes) throws Exception;
}
