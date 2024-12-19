package com.zb.kl.busi.service;

import java.util.Map;

/**
 * @date 2024/12/13 15:03
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface BackupRecoverService {
    Map<String, Object> createSnapshot(String snapshotName);

    Map<String, Object> createSnapshotAndUpload(String snapshotName);

    void restoreSnapshot(String bucketName, String objectName);

    void downloadSnapshot(String bucketName, String objectName);

    void deleteSnapshot(String objectName);

    void create(String snapshotName);

    void restore(String snapshotName);
}
