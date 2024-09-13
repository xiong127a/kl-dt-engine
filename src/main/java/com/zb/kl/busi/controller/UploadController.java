package com.zb.kl.busi.controller;

import com.zb.kl.busi.service.UploadService;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.utils.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * @date 2024/9/11 15:48
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@RequiredArgsConstructor
@Slf4j
@RestController
public class UploadController {
    private final UploadService uploadService;

    @PostMapping("/upload")
    public Response<String> upload(@RequestParam("file") MultipartFile multipartFile) {
        log.info("Upload start...");

        try {
            String fileName = uploadService.upload(multipartFile);

            log.info("Upload completed [objectName={}].", fileName);

            return Response.success(fileName);
        } catch (Exception e) {
            log.error("Upload error", e);

            return Response.failure();
        }
    }

    @GetMapping("/download")
    public Response<String> download(@RequestParam("fileName") String fileName) {
        log.info("Download [{}] start...", fileName);

        try {
            String downloadUrl = uploadService.download(fileName);

            log.info("Download completed.");

            return Response.success(downloadUrl);
        } catch (Exception e) {
            log.info("Download error", e);

            throw CommonException.error("Download error.");
        }
    }
}
