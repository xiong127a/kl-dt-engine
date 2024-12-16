package com.zb.kl.busi.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.crypto.digest.MD5;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.BackupRecoverService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.util.IgniteCacheUtil2;
import com.zb.kl.util.SafeZipExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Override
    public Map<String, Object> createSnapshot(String snapshotName) {
        try {
            //打快照
//            ignite.snapshot().createSnapshot(snapshotName).get();
            Set<String> aliveNodeIp = igniteCacheUtil.getSet(Constant.ALIVE_ENGINE_NODE_IP);

            /*if (aliveNodeIp == null){
                log.info("No engine survival node information was obtained.");
                return null;
            }
            String localIp = NetUtil.getFirstNonLoopbackAddress(true, false);
            aliveNodeIp.remove(localIp);*/
            aliveNodeIp = new HashSet<>();
            aliveNodeIp.add("127.0.0.1");

            String url;
            String otherSnapshotName;
            String nodeId;
            RestTemplate restTemplate = new RestTemplate();
            //当前节点快照文件夹 /opt/apps/ignite/snapshots/testSnapshot
            String currentNodeSnapshotPath = workDirectory + "/snapshots/" + snapshotName;
            for (String nodeIp : aliveNodeIp) {
                url = "http://" + nodeIp + ":7667/kunlun/download/zipFile?snapshotName=" + snapshotName;

                byte[] fileBytes = restTemplate.getForObject(url, byte[].class);

                // 处理文件字节 其他节点快照文件夹加后缀 /opt/apps/ignite/snapshots/testSnapshot.zip_192.168.1.104
                otherSnapshotName = String.format("%s/snapshots/%s.zip", workDirectory, snapshotName);
                try (FileOutputStream fos = new FileOutputStream(otherSnapshotName)) {
                    fos.write(fileBytes);
                } catch (IOException e) {
                    log.error("Failed to download snapshot.", e);
                    continue;
                }

                //解压文件夹
                SafeZipExtractor.extractZipFile(otherSnapshotName, currentNodeSnapshotPath);
                //删除旧文件
                restTemplate.delete("http://" + nodeIp + ":7667/kunlun/download/delFile?snapshotName=" + snapshotName);
            }

            //将组织好的快照文件打压缩包，上传minio
            File sourceFile = FileUtil.file(currentNodeSnapshotPath);
            File zipFile = ZipUtil.zip(sourceFile);
            String hex16 = MD5.create().digestHex16(zipFile);

            String name = String.format("_%s_%s.kld", DateUtil.format(DateUtil.date(), DatePattern.PURE_DATETIME_PATTERN), hex16);
            Files.move(zipFile.toPath(), Path.of(currentNodeSnapshotPath + name));

            //按照规则将所有目录收集起来上传minio
            MinIoUploadResDTO uploadResDTO = minioAble.upload(new FileInputStream(currentNodeSnapshotPath + name),
                    "snapshots", "", MediaType.APPLICATION_OCTET_STREAM_VALUE, name);
            Map<String, Object> result = Maps.newHashMap();
            result.put("bucketName", "snapshots");
            result.put("objectName", uploadResDTO.getMinFileName());

            //删除本节点文件
            FileUtil.del(currentNodeSnapshotPath);
            FileUtil.del(currentNodeSnapshotPath + name);

            return result;
        } catch (Exception e) {
            log.error("Backup failure.", e);
            return null;
        }
    }

    @Override
    public void restoreSnapshot(MultipartFile file) {
        //分发到所有引擎节点snapshot下


        //执行恢复快照操作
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
    }
}
