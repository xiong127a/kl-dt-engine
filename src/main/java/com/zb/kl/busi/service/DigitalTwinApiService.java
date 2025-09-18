package com.zb.kl.busi.service;

import com.zb.kl.kldtcommons.utils.response.Response;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @date 2024/4/11 15:25
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface DigitalTwinApiService {
    /**
     * 执行孪生体服务
     *
     * @param params
     * @param twinCode
     * @param serviceCode
     * @param accept
     * @param response
     * @param format
     * @return
     * @throws Exception
     */
    Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode, String accept, HttpServletResponse response, String format) throws Exception;

    /**
     * 执行资源服务
     *
     * @param params
     * @param resourceName
     * @param serviceCode
     * @return
     */
    Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceCode);

    Object invokeDatasourceService(Map<String, Object> params, String datasourceInstanceId, String serviceCode);

    Object invokeModelService(Map<String, Object> params, String abilityCode, String twinCode, String entityCode, String propCode, String serviceCode) throws Exception;

    Object invokeDigitalTwinStreamService(MultipartFile file, String twinCode, Map<String, Object> params);

    /**
     * 预览文件
     * @param filename
     * @return
     */
    ResponseEntity<ByteArrayResource> previewFile(String filename);

    /**
     * 移除文件
     * @param filenames
     * @return
     */
    void removeFiles(Set<String> filenames);
}
