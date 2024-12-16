package com.zb.kl.busi.controller;

import cn.hutool.crypto.digest.MD5;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.BackupRecoverService;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @date 2024/12/11 16:40
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Api(value = "ignite 备份/恢复", tags = "ignite 备份/恢复")
@RestController
@RequestMapping("/backup")
public class BackupRecoverController {
    @Resource
    private Ignite ignite;

    @Resource
    private BackupRecoverService backupRecoverService;

    @Resource
    private ObjectMapper objectMapper;

    @GetMapping("/createSnapshot")
    public Response<Map<String, Object>> createSnapshot(String snapshotName) {
        try {
            log.info("BackupRecoverController createSnapshot snapshotName[{}] start...",snapshotName);

            Map<String, Object> result = backupRecoverService.createSnapshot(snapshotName);

            log.info("BackupRecoverController createSnapshot completed result=[{}].",objectMapper.writeValueAsString(result));

            return Response.success(result);
        } catch (Exception e) {
            log.error("Backup failure.", e);
            return Response.failure();
        }
    }

    public static void main(String[] args) {
        String hex16 = MD5.create().digestHex16("");
        System.out.println(hex16);
    }

    @PostMapping("/restoreSnapshot")
    public Response<Void> restoreSnapshot(MultipartFile file) {
        try {
            log.info("BackupRecoverController restoreSnapshot snapshotName[{}] start...",file.getName());

            backupRecoverService.restoreSnapshot(file);

            log.info("BackupRecoverController restoreSnapshot completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("Backup failure.", e);
            return Response.failure(e.getMessage());
        }
    }

    @GetMapping("/restoreSnapshot")
    public void restoreSnapshot(String snapshotName) {
        ignite.destroyCaches(List.of("BUILDER",
                "builder_aspect",
                "builder_relation",
                "builder_twinning",
                "builder_twinning_version",
                "digital_system_path",
                "instance_twin",
                "builder_data_schema",
                "digital_twin_entity",
                "digital_twin_entity_relation",
                "ignite-sys-cache",
                "engineCache",
                "redisCache",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_RELATION",
                "SQL_BUILDER_DIGITAL_TWIN_ENTITY_ALIAS"));

        ignite.snapshot().restoreSnapshot(snapshotName, null).get();
    }

    @PostMapping("")
    public void downloadSnapshot() {
        log.info("DownloadSnapshot start...");

        //下载快照

        log.info("DownloadSnapshot completed.");
    }
}
