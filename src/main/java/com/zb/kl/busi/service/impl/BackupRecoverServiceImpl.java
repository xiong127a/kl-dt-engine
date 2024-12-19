package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.crypto.digest.MD5;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.BackupRecoverService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.util.IgniteCacheUtil2;
import com.zb.kl.util.SafeZipExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.*;
import java.util.*;

/**
 * @date 2024/12/13 15:03
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
public class BackupRecoverServiceImpl implements BackupRecoverService {
    @Value("${ignite.workDirectory}")
    private String workDirectory;

    @Resource
    private IgniteCacheUtil2 igniteCacheUtil;

    @Resource
    private Ignite ignite;

    @Resource
    private MinioAble minioAble;

    private final String localIp = NetUtil.getFirstNonLoopbackAddress(true, false);
    @Value("${minio.backupBucketName}")
    private String backupBucketName;
    @Value("${backup.drop.cacheNames}")
    private List<String> cacheNames;
    @Value("${backup.drop.tableNames}")
    private List<String> tableNames;
    @Resource
    private ObjectMapper objectMapper;

    @Override
    public Map<String, Object> createSnapshot(String snapshotName) {
        try {
            //打快照
            ignite.snapshot().createSnapshot(snapshotName).get();
            Set<String> aliveNodeIp = igniteCacheUtil.getSet(Constant.ALIVE_ENGINE_NODE_IP);

            if (aliveNodeIp == null) {
                log.warn("No engine survival node information was obtained.");
                return null;
            }
            aliveNodeIp.remove(localIp);

            String url;
            String otherRelativeFilePath;
            String responseStr;
            Map<String, Object> responseMap;
            //当前节点快照文件夹 /opt/apps/ignite/snapshots/testSnapshot
            String currentRelativePath = workDirectory + "/snapshots/";
            String currentRelativeFilePath = currentRelativePath + snapshotName;
            for (String nodeIp : aliveNodeIp) {
                url = String.format("http://%s:7667/kunlun/backup/createSnapshotAndUpload?snapshotName=%s", nodeIp, snapshotName);
                responseStr = HttpUtil.get(url);
                responseMap = objectMapper.readValue(responseStr, new TypeReference<>() {
                });

                if (null == responseMap || Integer.parseInt(String.valueOf(responseMap.get("code"))) != Response.COMMON_SUCCESS) {
                    log.error("Ignite node snapshot collection failed [result={}].", objectMapper.writeValueAsString(responseMap));

                    throw new RuntimeException(String.format("Ignite node snapshot collection failed [result=%s].", objectMapper.writeValueAsString(responseMap)));
                }

                //下载其他节点的快照压缩包
                Map<String, String> data = (Map<String, String>) responseMap.get("data");
                String bucketName = data.get("bucketName");
                String objectName = data.get("objectName");

                // 将其他节点的快照压缩包写到当前节点目录下
                otherRelativeFilePath = currentRelativeFilePath + ".zip";
                try (InputStream inputStream = minioAble.getObject(bucketName, objectName);
                     FileOutputStream fos = new FileOutputStream(otherRelativeFilePath)) {

                    fos.write(inputStream.readAllBytes());
                    //将其他节点的压缩包删除
                    minioAble.removeObject(bucketName, objectName);
                } catch (IOException e) {
                    log.error("Failed to download snapshot.", e);
                    throw new RuntimeException(e);
                }

                // 将其他节点的快照压缩包解压到当前快照文件夹
                SafeZipExtractor.extractZipFile(otherRelativeFilePath, currentRelativeFilePath);
            }

            //将组织好的快照文件打压缩包，上传minio
            File sourceFile = FileUtil.file(currentRelativeFilePath);
            File zipFile = ZipUtil.zip(sourceFile);

            String hex16 = MD5.create().digestHex16(zipFile);
            // 压缩包改的名字 test_20241219142858_ew5845.kld
            String renameZipName = String.format("%s_%s_%s.kld", snapshotName, DateUtil.format(DateUtil.date(), DatePattern.PURE_DATETIME_PATTERN), hex16.substring(0, 6));
            // 改完名之后压缩包相对路径
            File destFile = new File(currentRelativePath + renameZipName);
            zipFile.renameTo(destFile);

            //按照规则将所有目录收集起来上传minio
            minioAble.putObject(backupBucketName, renameZipName, new FileInputStream(destFile), MediaType.APPLICATION_OCTET_STREAM_VALUE);
            Map<String, Object> result = Maps.newHashMap();
            result.put("bucketName", backupBucketName);
            result.put("objectName", renameZipName);

            // 删除本地文件
            FileUtil.del(sourceFile);
            FileUtil.del(destFile);

            return result;
        } catch (Exception e) {
            log.error("Backup failure.", e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public Map<String, Object> createSnapshotAndUpload(String snapshotName) {
        try {
            String currentNodeSnapshotPath = workDirectory + "/snapshots/" + snapshotName;
            File sourceFile = new File(currentNodeSnapshotPath);
            File zip = ZipUtil.zip(sourceFile);

            //按照规则将所有目录收集起来上传minio
            minioAble.putObject(backupBucketName, zip.getName(), new FileInputStream(zip), MediaType.APPLICATION_OCTET_STREAM_VALUE);
            Map<String, Object> result = Maps.newHashMap();

            result.put("bucketName", backupBucketName);
            result.put("objectName", zip.getName());

            //删除本地文件
            FileUtil.del(sourceFile);
            FileUtil.del(zip);

            return result;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void restoreSnapshot(String bucketName, String objectName) {
        //所有引擎节点从minio下载快照压缩包
        Set<String> aliveNodeIp = igniteCacheUtil.getSet(Constant.ALIVE_ENGINE_NODE_IP);

        if (aliveNodeIp == null) {
            log.info("No engine survival node information was obtained.");
            return;
        }
        aliveNodeIp.remove(localIp);

        //其他engine节点从minio下载快照压缩包，放到ignite存储目录下并解压
        String url;
        for (String ip : aliveNodeIp) {
            url = String.format("http://%s:7667/kunlun/backup/downloadSnapshot?bucketName=%s&objectName=%s", ip, bucketName, objectName);
            HttpUtil.get(url);
        }

        //当前节点从minio下载快照压缩包，放到ignite存储目录下并解压
        downloadSnapshot(bucketName, objectName);

        log.info("缓存销毁开始...");
        //销毁缓存
        ignite.destroyCache("BUILDER");
        ignite.destroyCache("engineCache");
        ignite.destroyCache("redisCache");
        if (null != cacheNames && !cacheNames.isEmpty()) {
            for (String cacheName : cacheNames) {
                ignite.destroyCache(cacheName);
            }
        }
        //销毁表
        if (null != tableNames && !tableNames.isEmpty()) {
            for (String tableName : tableNames) {
                ignite.destroyCache("SQL_BUILDER_" + tableName.toUpperCase(Locale.ROOT));
            }
        }
        log.info("缓存销毁完成.");

        log.info("快照恢复开始...");
        //执行恢复快照操作
        //todo 异步操作？
        ignite.snapshot().restoreSnapshot(objectName.split("_")[0], null);
        log.info("快照恢复完成.");


        //删除minio文件
        minioAble.removeObject(bucketName, objectName);
        log.info("minio快照压缩包删除完成.");

        //删除快照
        /*for (String ip : aliveNodeIp) {
            url = String.format("http://%s:7667/kunlun/backup/deleteSnapshot?objectName=%s", ip, objectName);
            HttpUtil.get(url);
        }

        //删除本节点的快照
        deleteSnapshot(objectName);*/
    }

    @Override
    public void downloadSnapshot(String bucketName, String objectName) {
        //从minio下载快照压缩包 将快照写入本节点ignite存储目录下
        String snapshotPath = workDirectory + "/snapshots/";
        String snapshotFilePath = snapshotPath + objectName;
        try (InputStream inputStream = minioAble.getObject(bucketName, objectName);
             FileOutputStream fos = new FileOutputStream(snapshotFilePath)) {
            fos.write(inputStream.readAllBytes());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        log.info("快照写入当前节点完成.");

        //校验压缩包有没有被篡改
        String[] split = objectName.split("_");
        String snapshotName = split[0];
        String digestedHex16Pre = split[2].replace(".kld", "");
        String digestedHex16 = MD5.create().digestHex16(new File(snapshotFilePath));
        if (!digestedHex16Pre.equals(digestedHex16.substring(0, 6))) {
            log.error("压缩包被篡改过，请勿解压！");

            throw new RuntimeException("压缩包被篡改过，请勿解压！");
        }

        //解压ignite快照压缩包
        try {
            SafeZipExtractor.extractZipFile(snapshotFilePath, snapshotPath + snapshotName);
            log.info("快照压缩包解压完成");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void deleteSnapshot(String objectName) {
        log.info("节点快照删除开始...");
        String snapshotPath = workDirectory + "/snapshots/";
        FileUtil.del(snapshotPath + objectName);
        FileUtil.del(snapshotPath + objectName.split("_")[0]);
        log.info("节点快照删除完成.");
    }

    @Override
    public void create(String snapshotName) {
        ignite.snapshot().createSnapshot(snapshotName);
    }

    @Override
    public void restore(String snapshotName) {
        //销毁缓存
        ignite.destroyCache("BUILDER");
        ignite.destroyCache("engineCache");
        ignite.destroyCache("redisCache");
        if (null != cacheNames && !cacheNames.isEmpty()) {
            for (String cacheName : cacheNames) {
                ignite.destroyCache(cacheName);
            }
        }
        //销毁表
        if (null != tableNames && !tableNames.isEmpty()) {
            for (String tableName : tableNames) {
                ignite.destroyCache("SQL_BUILDER_" + tableName.toUpperCase(Locale.ROOT));
            }
        }

        //执行恢复快照操作
        ignite.snapshot().restoreSnapshot(snapshotName, null);
    }
}
