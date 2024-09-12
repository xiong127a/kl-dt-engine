package com.zb.kl.busi.controller;

import com.zb.kl.config.MinioComponent;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.utils.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

/**
 * @date 2024/9/11 15:48
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Slf4j
@Controller
public class UploadController {
    private final MinioComponent minioComponent;

    @Value("${minio.multimediaBucketName}")
    private String bucketName;

    @PostMapping("/upload")
    public Response<String> upload(@RequestParam("file") MultipartFile multipartFile) {
        log.info("Upload start...");

        try {
            if (multipartFile.isEmpty()) {
                log.error("MultipartFile cannot be blank.");

                throw CommonException.error("MultipartFile cannot be blank.");
            }

            String contentType = multipartFile.getContentType();
            String originalFilename = multipartFile.getOriginalFilename();
            System.out.println(originalFilename);

            System.out.println(contentType);

            String fileUrl = minioComponent.upload(multipartFile, bucketName, "").getMinFileUrl();

            log.info("Upload completed [fileUrl={}].", fileUrl);

            return Response.success(fileUrl);
        } catch (Exception e) {
            log.error("Upload error", e);

            return Response.failure();
        }
    }
}
