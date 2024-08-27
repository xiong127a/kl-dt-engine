package com.zb.kl.persistence;

import com.zb.kl.config.MinioComponent;
import com.zb.kl.kldtppp.entity.dto.ObjectStorageSaveDto;
import com.zb.kl.kldtppp.objectstorage.ObjectStoragePersistence;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;

/**
 * @date 2024/8/26 14:35
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Repository
@Slf4j
public class Minio implements ObjectStoragePersistence {
    @Value("${minio.objectStorageBucketName}")
    private String bucketName;
    @Resource
    private MinioComponent minioComponent;

    @Override
    public String save(ObjectStorageSaveDto saveDto) {
        String objectName = String.format("%s#%s#%s#%s", saveDto.getEntityCode(), saveDto.getEntityPropCode(),
                saveDto.getAspectAttrCode(), saveDto.getMillis());

        minioComponent.putObject(bucketName, objectName, saveDto.getAspectPropStream(), saveDto.getContentType());

        return objectName;
    }

}
