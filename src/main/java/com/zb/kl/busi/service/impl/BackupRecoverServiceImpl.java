package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.crypto.digest.MD5;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Stopwatch;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.BackupRecoverService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtskeleton.entity.DynamicCreationTableInfo;
import com.zb.kl.kldtskeleton.mapper.DynamicCreationTableInfoMapper;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.util.IgniteCacheUtil2;
import com.zb.kl.util.SafeZipExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.lang.IgniteFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.io.*;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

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

    @Resource
    private DynamicCreationTableInfoMapper dynamicCreationTableInfoMapper;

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
            Stopwatch started = Stopwatch.createStarted();
            //打快照
            log.warn("打快照开始...");

            Set<String> aliveNodeIp = igniteCacheUtil.getSet(Constant.ALIVE_ENGINE_NODE_IP);

            if (aliveNodeIp == null) {
                log.warn("No engine survival node information was obtained.");
                return null;
            }
            aliveNodeIp.remove(localIp);

            ignite.snapshot().createSnapshot(snapshotName).get();
            log.warn("打快照完成.");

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
            log.warn("打快照压缩开始...");
            File zipFile = ZipUtil.zip(sourceFile);
            log.warn("打快照压缩完成.");

            String hex16 = MD5.create().digestHex16(zipFile);
            // 压缩包改的名字 test_20241219142858_ew5845.kld
            String renameZipName = String.format("%s_%s_%s.kld", snapshotName, DateUtil.format(DateUtil.date(), DatePattern.PURE_DATETIME_PATTERN), hex16.substring(0, 6));
            // 改完名之后压缩包相对路径
            File destFile = new File(currentRelativePath + renameZipName);
            zipFile.renameTo(destFile);

            //按照规则将所有目录收集起来上传minio
            log.warn("快照压缩包上传minio开始...");
            minioAble.putObject(backupBucketName, renameZipName, new FileInputStream(destFile), MediaType.APPLICATION_OCTET_STREAM_VALUE);
            log.warn("快照压缩包上传minio完成.");
            Map<String, Object> result = Maps.newHashMap();
            result.put("bucketName", backupBucketName);
            result.put("objectName", renameZipName);

            // 删除本地文件
            log.warn("删除本地快照文件开始...");
            FileUtil.del(sourceFile);
            FileUtil.del(destFile);
            log.warn("删除本地快照文件完成.");
            log.warn("创建备份总耗时[{}].", started.stop());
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
            log.warn("打快照压缩开始...");
            File zip = ZipUtil.zip(sourceFile);
            log.warn("打快照压缩完成.");

            //按照规则将所有目录收集起来上传minio
            log.warn("快照压缩包上传minio开始...");
            minioAble.putObject(backupBucketName, zip.getName(), new FileInputStream(zip), MediaType.APPLICATION_OCTET_STREAM_VALUE);
            log.warn("快照压缩包上传minio完成.");
            Map<String, Object> result = Maps.newHashMap();

            result.put("bucketName", backupBucketName);
            result.put("objectName", zip.getName());

            //删除本地文件
            log.warn("删除本地快照文件开始...");
            FileUtil.del(sourceFile);
            FileUtil.del(zip);
            log.warn("删除本地快照文件完成.");

            return result;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void restoreSnapshot(String bucketName, String objectName) {
        //所有引擎节点从minio下载快照压缩包
        Stopwatch started = Stopwatch.createStarted();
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

        //删除minio文件
        log.warn("minio快照压缩包删除开始...");
        minioAble.removeObject(bucketName, objectName);
        log.info("minio快照压缩包删除完成.");

        log.warn("缓存销毁开始...");
        //销毁缓存
        destroyCache();

        log.warn("缓存销毁完成.");

        log.warn("快照恢复开始...");
        //执行恢复快照操作
        IgniteFuture<Void> igniteFuture = ignite.snapshot().restoreSnapshot(objectName.split("_")[0], null);

        // 最多等待5秒钟，超过5秒还没有恢复完成的话，不删除快照文件了
        igniteFuture.get(5, TimeUnit.MINUTES);
        if (igniteFuture.isDone()) {
            log.warn("快照恢复完成.");

            log.warn("其他节点快照删除开始...");
            //删除快照
            for (String ip : aliveNodeIp) {
                url = String.format("http://%s:7667/kunlun/backup/deleteSnapshot?objectName=%s", ip, objectName);
                HttpUtil.get(url);
            }
            log.warn("其他节点快照删除完成.");
            log.warn("本节点快照删除开始...");
            deleteSnapshot(objectName);
            log.warn("本节点快照删除完成...");
            log.warn("恢复备份总耗时[{}].", started.stop());

            return;
        }
        log.error("超过5分钟没有恢复完成.");
        throw new RuntimeException("超过5分钟没有恢复完成.");
    }

    @Override
    public void downloadSnapshot(String bucketName, String objectName) {
        //从minio下载快照压缩包 将快照写入本节点ignite存储目录下
        String snapshotPath = workDirectory + "/snapshots/";
        String snapshotFilePath = snapshotPath + objectName;
        log.warn("快照压缩包下载写入开始...");
        try (InputStream inputStream = minioAble.getObject(bucketName, objectName);
             FileOutputStream fos = new FileOutputStream(snapshotFilePath)) {
            fos.write(inputStream.readAllBytes());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        log.warn("快照压缩包下载写入完成.");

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
            log.warn("快照压缩包开始解压...");
            SafeZipExtractor.extractZipFile(snapshotFilePath, snapshotPath + snapshotName);
            log.warn("快照压缩包解压完成");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void deleteSnapshot(String objectName) {
        log.warn("快照删除开始...");
        String snapshotPath = workDirectory + "/snapshots/";
        FileUtil.del(snapshotPath + objectName);
        FileUtil.del(snapshotPath + objectName.split("_")[0]);
        log.warn("快照删除完成.");
    }

    @Override
    public void create(String snapshotName) {
        ignite.snapshot().createSnapshot(snapshotName);
    }

    @Override
    public void restore(String snapshotName) {
        destroyCache();

        //执行恢复快照操作
        ignite.snapshot().restoreSnapshot(snapshotName, null).get();
    }

    private void destroyCache() {
        //销毁缓存
        ignite.destroyCache("BUILDER");
        ignite.destroyCache("engineCache");
        ignite.destroyCache("redisCache");
        //销毁表
        if (null != cacheNames && !cacheNames.isEmpty()) {

            for (String cacheName : cacheNames) {
                // 销毁缓存
                ignite.destroyCache(cacheName);
                // 销毁表
                ignite.destroyCache("SQL_BUILDER_" + cacheName.toUpperCase(Locale.ROOT));
            }
        }
        if (null != tableNames && !tableNames.isEmpty()) {
            for (String tableName : tableNames) {
                ignite.destroyCache("SQL_BUILDER_" + tableName.toUpperCase(Locale.ROOT));
            }
        }
        List<DynamicCreationTableInfo> dynamicCreationTableInfos;
        try {
            dynamicCreationTableInfos = dynamicCreationTableInfoMapper.selectList(Wrappers.lambdaQuery(DynamicCreationTableInfo.class));
        }catch (Exception e){
            log.error("找不到数据表，ignite db目录是新建的，不用再销毁动态创建的表",e);
            return;
        }

        if (!dynamicCreationTableInfos.isEmpty()) {

            for (DynamicCreationTableInfo dynamicCreationTableInfo : dynamicCreationTableInfos) {
                ignite.destroyCache("SQL_BUILDER_" + dynamicCreationTableInfo.getTableName().toUpperCase(Locale.ROOT));
            }
        }

        ignite.destroyCache("SQL_BUILDER_DYNAMIC_CREATION_TABLE_INFO");
    }
}
