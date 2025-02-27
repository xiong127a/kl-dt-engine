package com.zb.kl.busi.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.busi.service.BackupRecoverService;
import com.zb.kl.kldtcommons.utils.response.Response;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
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
    private BackupRecoverService backupRecoverService;

    @Resource
    private ObjectMapper objectMapper;

    @ApiOperation(value = "将ignite server快照上传到minio， builder节点调用")
    @ApiImplicitParam(name = "snapshotName", value = "快照名称", example = "test1")
    @GetMapping("/createSnapshot")
    public Response<Map<String, Object>> createSnapshot(String snapshotName) {
        try {
            log.info("BackupRecoverController createSnapshot snapshotName[{}] start...", snapshotName);

            Map<String, Object> result = backupRecoverService.createSnapshot(snapshotName);

            log.info("BackupRecoverController createSnapshot completed result=[{}].", objectMapper.writeValueAsString(result));

            return Response.success(result);
        } catch (Exception e) {
            log.error("CreateSnapshot failure.", e);
            return Response.failure();
        }
    }

    @ApiOperation(value = "快照恢复，builder节点调用")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "bucketName", value = "桶名", example = "digital-twin-backup"),
            @ApiImplicitParam(name = "objectName", value = "对象名称", example = "test1_20241219190627_17035d.kld")
    })
    @GetMapping("/restoreSnapshot")
    public Response<Void> restoreSnapshot(String bucketName, String objectName) {
        try {
            log.info("BackupRecoverController restoreSnapshot [bucketName={}][objectName={}] start...", bucketName, objectName);

            backupRecoverService.restoreSnapshot(bucketName, objectName);

            log.info("BackupRecoverController restoreSnapshot completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("RestoreSnapshot failure.", e);
            return Response.failure(e.getMessage());
        }
    }

    @ApiOperation(value = "创建快照并上传minio，备份操作时，engine节点内部调用接口")
    @ApiImplicitParam(name = "snapshotName", value = "快照名称", example = "test1")
    @GetMapping("/createSnapshotAndUpload")
    public Response<Map<String, Object>> createSnapshotAndUpload(String snapshotName) {
        try {
            log.info("BackupRecoverController createSnapshotAndUpload snapshotName[{}] start...", snapshotName);

            Map<String, Object> result = backupRecoverService.createSnapshotAndUpload(snapshotName);

            log.info("BackupRecoverController createSnapshotAndUpload completed result=[{}].", objectMapper.writeValueAsString(result));

            return Response.success(result);
        } catch (Exception e) {
            log.error("CreateSnapshotAndUpload failure.", e);
            return Response.failure();
        }
    }

    @ApiOperation(value = "恢复快照从minio下载ignite快照压缩包，放到本节点ignite存储目录下，下载快照时，engine节点内部调用接口")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "bucketName", value = "桶名", example = "digital-twin-backup"),
            @ApiImplicitParam(name = "objectName", value = "对象名称", example = "test1_20241219190627_17035d.kld")
    })
    @GetMapping("/downloadSnapshot")
    public Response<Void> downloadSnapshot(String bucketName, String objectName) {
        try {
            log.info("BackupRecoverController downloadSnapshot [bucketName={}][objectName={}] start...", bucketName, objectName);

            backupRecoverService.downloadSnapshot(bucketName, objectName);

            log.info("BackupRecoverController downloadSnapshot completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("DownloadSnapshot failure.", e);
            return Response.failure(e.getMessage());
        }
    }

    @ApiOperation(value = "删除engine节点快照文件，删除节点下快照文件时，engine节点内部调用")
    @ApiImplicitParam(name = "objectName", value = "对象名称",example = "test1_20241219190627_17035d.kld")
    @GetMapping("/deleteSnapshot")
    public Response<Void> deleteSnapshot(String objectName) {
        try {
            log.info("BackupRecoverController deleteSnapshot objectName[{}] start...", objectName);

            backupRecoverService.deleteSnapshot(objectName);

            log.info("BackupRecoverController deleteSnapshot completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("DeleteSnapshot failure.", e);
            return Response.failure();
        }
    }

    @ApiOperation(value = "备份，本地测试使用")
    @ApiImplicitParam(name = "snapshotName", value = "快照名称",example = "test1")
    @GetMapping("/create")
    public Response<Void> create(String snapshotName) {
        try {
            log.info("BackupRecoverController create snapshotName[{}] start...", snapshotName);

            backupRecoverService.create(snapshotName);

            log.info("BackupRecoverController create completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("Create failure.", e);
            return Response.failure();
        }
    }

    @ApiOperation(value = "恢复，本地测试使用")
    @ApiImplicitParam(name = "snapshotName", value = "快照名称",example = "test1")
    @GetMapping("/restore")
    public Response<Void> restore(String snapshotName) {
        try {
            log.info("BackupRecoverController restore snapshotName[{}] start...", snapshotName);

            backupRecoverService.restore(snapshotName);

            log.info("BackupRecoverController restore completed.");

            return Response.success();
        } catch (Exception e) {
            log.error("Create restore.", e);
            return Response.failure();
        }
    }
}
