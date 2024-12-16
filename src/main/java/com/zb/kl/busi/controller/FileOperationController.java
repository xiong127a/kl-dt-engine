package com.zb.kl.busi.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ZipUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;

@Controller
@RequestMapping("/download")
public class FileOperationController {
    @Value("${ignite.workDirectory}")
    private String workDirectory;

    @GetMapping("/zipFile")
    public ResponseEntity<InputStreamResource> downloadZipFile(String snapshotName) throws IOException {
        // 文件路径
        String filePath = workDirectory + "/test/" + snapshotName;
        // 检查文件是否存在
        File file = new File(filePath);
        if (!file.exists()) {
            throw new FileNotFoundException("File not found: " + filePath);
        }
        // 创建文件输入流
        File zip = ZipUtil.zip(file);
        FileInputStream fileInputStream = new FileInputStream(zip);
        // 创建资源对象
        InputStreamResource resource = new InputStreamResource(fileInputStream);
        // 设置响应头
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + zip.getName());

        // 返回响应实体
        return ResponseEntity.ok().headers(headers).contentLength(zip.length()).contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource);
    }

    @DeleteMapping("/delFile")
    public ResponseEntity<Void> delFile(String snapshotName) throws IOException {
        // 文件路径
        String filePath = workDirectory + "/test/" + snapshotName;
        // 检查文件是否存在
        File file = new File(filePath);
        if (!file.exists()) {
            throw new FileNotFoundException("File not found: " + filePath);
        }
        //删除旧文件
        FileUtil.del(filePath);
        FileUtil.del(filePath + ".zip");

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/uploadFile")
    public ResponseEntity<Void> uploadFile(MultipartFile file) throws IOException {
        // 文件路径
//        String filePath = workDirectory + "/test/" + snapshotName;
//        // 检查文件是否存在
//        File file = new File(filePath);
//        if (!file.exists()) {
//            throw new FileNotFoundException("File not found: " + filePath);
//        }
//        //删除旧文件
//        FileUtil.del(filePath);
//        FileUtil.del(filePath + ".zip");

        return ResponseEntity.ok().build();
    }

    @ExceptionHandler(FileNotFoundException.class)
    public ResponseEntity<String> handleFileNotFoundException(FileNotFoundException ex) {
        return ResponseEntity.notFound().build();
    }
}