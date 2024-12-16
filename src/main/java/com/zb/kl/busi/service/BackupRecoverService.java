package com.zb.kl.busi.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * @date 2024/12/13 15:03
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface BackupRecoverService {
    Map<String, Object> createSnapshot(String snapshotName);

    void restoreSnapshot(MultipartFile file);
}
