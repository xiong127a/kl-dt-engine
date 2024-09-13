package com.zb.kl.busi.service.impl;

import com.google.common.collect.Lists;
import com.zb.kl.busi.service.UploadService;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.List;

/**
 * @date 2024/9/12 14:58
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
public class UploadServiceImpl implements UploadService {
    @Resource
    private MinioAble minioComponent;

    @Value("${minio.multimediaBucketName}")
    private String bucketName;

    //unstructured type
    private final List<String> VIDEO_TYPE = Lists.newArrayList(DataType.MP4.name(), DataType.AVI.name(), DataType.WMS.name());

    private final List<String> PICTURE_TYPE = Lists.newArrayList(DataType.JPEG.name(), DataType.JPG.name(), DataType.PNG.name());

    @Override
    public String upload(MultipartFile multipartFile) throws Exception {
        if (multipartFile.isEmpty()) {
            log.error("MultipartFile cannot be blank.");

            throw CommonException.error("MultipartFile cannot be blank.");
        }

        return minioComponent.upload(multipartFile, bucketName, "").getMinFileName();
    }

    @Override
    public String download(String fileName) {
        return minioComponent.getObjectUrl(bucketName, fileName, 7);
    }
}
