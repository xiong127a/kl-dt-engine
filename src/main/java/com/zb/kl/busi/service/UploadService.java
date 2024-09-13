package com.zb.kl.busi.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * @date 2024/9/12 14:58
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface UploadService {
    String upload(MultipartFile multipartFile) throws Exception;

    String download(String fileName);
}
