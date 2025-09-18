package com.zb.kl.config;

import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import io.minio.*;
import io.minio.http.Method;
import io.minio.messages.Bucket;
import io.minio.messages.DeleteObject;
import io.minio.messages.Item;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @date 2024/9/12 19:32
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Component
public class MinioImpl implements MinioAble {
    @Resource
    private MinioClient minioClient;

    private static final String SEPARATOR_DOT = ".";

    private static final String SEPARATOR_ACROSS = "-";

    private static final String SEPARATOR_STR = "";

    public static final String MINIO_BUCKET_FILE_PATH = "ability-file/";

    /**
     * 默认过期时间(分钟)
     */
    private final static Integer DEFAULT_EXPIRY = 60 * 24 * 7;

    /**
     * 检查存储桶是否存在
     *
     * @param bucketName 存储桶名称
     * @return 是否存在
     */
    @SneakyThrows
    public boolean bucketExists(String bucketName) {
        return minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
    }

    /**
     * 创建存储桶
     * @param bucketName 存储桶名称
     */
    @SneakyThrows
    public void makeBucket(String bucketName) {
        if (!bucketExists(bucketName)) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
    }

    /**
     * 列出所有存储桶名称
     * @return 所有存储桶名称
     */
    @SneakyThrows
    public List<String> listBucketNames() {
        List<Bucket> list = listBuckets();
        return list.stream().filter(Objects::nonNull).map(Bucket::name).collect(Collectors.toList());
    }

    /**
     * 列出所有存储桶
     * @return 所有存储桶
     */
    @SneakyThrows
    public List<Bucket> listBuckets() {
        return minioClient.listBuckets();
    }

    /**
     * 删除存储桶
     * @param bucketName 存储桶名称
     * @return 是否成功
     */
    @SneakyThrows
    public boolean removeBucket(String bucketName) {
        Iterable<Result<Item>> myObjects = listObjects(bucketName);
        for (Result<Item> result : myObjects) {
            Item item = result.get();
            // 有对象文件，则删除失败
            if (item.size() > 0) {
                return false;
            }
        }
        // 删除存储桶，注意，只有存储桶为空时才能删除成功。
        minioClient.removeBucket(RemoveBucketArgs.builder().bucket(bucketName).build());
        return bucketExists(bucketName);
    }


    /**
     * 在test桶里创建文件夹对象 （此方法暂不用）
     * @param fileName 1
     */
    public void createFile(String fileName) {
        try {
            if (bucketExists("test")) {
                //minio服务器创建桶
                makeBucket("test");
            }
            minioClient.putObject(
                    PutObjectArgs.builder().bucket("test").object(fileName).stream(
                                    new ByteArrayInputStream(new byte[]{}), 0, -1)
                            .build());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 列出存储桶中的所有对象
     * @param bucketName 存储桶名称
     * @return 存储桶中的所有对象
     */
    @SneakyThrows
    public Iterable<Result<Item>> listObjects(String bucketName) {
        return minioClient.listObjects(ListObjectsArgs.builder().bucket(bucketName).build());
    }

    /**
     * 列出存储桶中的所有对象名称
     * @param bucketName 存储桶名称
     * @return 存储桶中的所有对象名称
     */
    @SneakyThrows
    public List<String> listObjectNames(String bucketName) {
        List<String> ret = Lists.newArrayList();
        Iterable<Result<Item>> myObjects = listObjects(bucketName);
        for (Result<Item> result : myObjects) {
            Item item = result.get();
            ret.add(item.objectName());
        }
        return ret;
    }

    /**
     * 列出存储桶中的所有对象
     * @param bucketName 存储桶名称
     * @param prefix 前缀
     * @return 存储桶中的所有对象
     */
    @SneakyThrows
    public Iterable<Result<Item>> listObjects(String bucketName, String prefix, Boolean recursive) {
        ListObjectsArgs.Builder builder = ListObjectsArgs.builder().bucket(bucketName);
        if (StrUtil.isNotBlank(prefix)) {
            builder.prefix(prefix);
        }
        if (recursive != null) {
            builder.recursive(recursive);
        }
        return minioClient.listObjects(builder.build());
    }

    /**
     * 列出存储桶中的所有对象名称
     * @param bucketName 存储桶名称
     * @return 存储桶中的所有对象名称
     */
    @SneakyThrows
    public List<String> listObjectNames(String bucketName, String prefix, Boolean recursive) {
        List<String> ret = Lists.newArrayList();
        Iterable<Result<Item>> myObjects = listObjects(bucketName, prefix, recursive);
        for (Result<Item> result : myObjects) {
            Item item = result.get();
            ret.add(item.objectName());
        }
        return ret;
    }

    /**
     * 文件上传
     * @param bucketName 桶名
     * @param multipartFile 文件流
     */
    @SneakyThrows
    public ObjectWriteResponse putObject(String bucketName, MultipartFile multipartFile) {
        makeBucket(bucketName);
        PutObjectArgs args = PutObjectArgs.builder()
                .bucket(bucketName)
                .object(multipartFile.getName())
                .contentType(multipartFile.getContentType())
                .stream(multipartFile.getInputStream(), multipartFile.getSize(), -1)
                .build();
        return minioClient.putObject(args);
    }

    /**
     * @param multipartFile
     * @param bucketName
     * @param directory image/
     * @return java.lang.String
     * @Description 文件上传
     */
    public MinIoUploadResDTO upload(MultipartFile multipartFile, String bucketName, String directory) throws Exception {
        this.makeBucket(bucketName);
        InputStream inputStream = multipartFile.getInputStream();
        directory = Optional.ofNullable(directory).orElse("");
        String minFileName = directory + minFileName(Objects.requireNonNull(multipartFile.getOriginalFilename()));
        //上传文件到指定目录
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(minFileName)
                .contentType(multipartFile.getContentType())
                .stream(inputStream, inputStream.available(), -1)
                .build());
        inputStream.close();
        // 返回生成文件名、访问路径
        return new MinIoUploadResDTO(minFileName, getObjectUrl(bucketName, minFileName, DEFAULT_EXPIRY));
    }

    /**
     *
     * @param inputStream
     * @param bucketName
     * @param directory
     * @param contentType
     * @param originalFileName
     * @return
     * @throws Exception
     */
    public MinIoUploadResDTO uploadInputStream(InputStream inputStream, String bucketName, String directory, String contentType, String originalFileName) throws Exception {
        this.makeBucket(bucketName);
        directory = Optional.ofNullable(directory).orElse("");
        String minFileName = directory + minFileName(Objects.requireNonNull(originalFileName));
        //上传文件到指定目录
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(minFileName)
                .contentType(contentType)
                .stream(inputStream, inputStream.available(), -1)
                .build());
        inputStream.close();
        // 返回生成文件名、访问路径
        return new MinIoUploadResDTO(minFileName, getObjectUrl(bucketName, minFileName, DEFAULT_EXPIRY));
    }

    /**
     * 获取访问对象的外链地址
     * 获取文件的下载url
     *
     * @param bucketName 存储桶名称
     * @param objectName 对象名称
     * @param expiry     过期时间(分钟) 最大为7天 超过7天则默认最大值
     * @return viewUrl
     */
    @SneakyThrows
    public String getObjectUrl(String bucketName, String objectName, Integer expiry) {
        expiry = expiryHandle(expiry);
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .method(Method.GET)
                        .bucket(bucketName)
                        .object(objectName)
                        .expiry(expiry)
                        .build()
        );
    }

    /**
     * 将分钟数转换为秒数
     *
     * @param expiry 过期时间(分钟数)
     * @return expiry
     */
    private static int expiryHandle(Integer expiry) {
        if (expiry == null || expiry <= 0) {
            return 7 * 24 * 60 * 60;
        }
        expiry = expiry * 60;
        if (expiry > 604800) {
            return 604800;
        }
        return expiry;
    }

    /**
     * @param originalFileName
     * @return java.lang.String
     * @Description 生成上传文件名
     */
    private String minFileName(String originalFileName) {
        String suffix = originalFileName;
        if (originalFileName.contains(SEPARATOR_DOT)) {
            suffix = originalFileName.substring(originalFileName.lastIndexOf(SEPARATOR_DOT));
        }
        return UUID.randomUUID().toString().replace(SEPARATOR_ACROSS, SEPARATOR_STR).toUpperCase() + suffix;
    }

    /**
     * 通过InputStream上传对象
     * @param bucketName  存储桶名称
     * @param objectName  存储桶里的对象名称 （支持目录，如：1/img.png）
     * @param in          要上传的流
     * @param contentType 要上传的文件类型 MimeTypeUtils.IMAGE_JPEG_VALUE
     * @return response
     */
    @SneakyThrows
    public ObjectWriteResponse putObject(String bucketName, String objectName, InputStream in, String contentType) {
        makeBucket(bucketName);
        PutObjectArgs args = PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(contentType)
                .stream(in, in.available(), -1)
                .build();
        ObjectWriteResponse writeResponse = minioClient.putObject(args);

        in.close();

        return writeResponse;
    }

    /**
     * 以流的形式获取一个文件对象
     * @param bucketName 存储桶名称
     * @param objectName 存储桶里的对象名称
     * @return 文件流
     */
    @SneakyThrows
    public InputStream getObject(String bucketName, String objectName) {
        if (!bucketExists(bucketName)) {
            return null;
        }
        StatObjectResponse resp = statObject(bucketName, objectName);

        return resp == null
                ? null
                : minioClient.getObject(GetObjectArgs.builder().bucket(bucketName).object(objectName).build());
    }

    public void downLoadFile() {
        //downLoadFile
    }


    /**
     * 获取对象的元数据
     * @param bucketName 存储桶名称
     * @param objectName 存储桶里的对象名称
     * @return response
     */
    @SneakyThrows
    public StatObjectResponse statObject(String bucketName, String objectName) {
        return !bucketExists(bucketName)
                ? null :
                minioClient.statObject(StatObjectArgs.builder().bucket(bucketName).object(objectName).build());

    }

    /**
     * 删除文件
     * @param bucketName 桶名
     * @param fileName 文件名（或相对路径，如：1/img.png）
     */
    @SneakyThrows
    public void removeObject(String bucketName, String fileName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucketName).object(fileName).build());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void removeObjects(String bucketName, Set<String> fileNames) {
        if (CollectionUtils.isEmpty(fileNames)) {
            return;
        }

        Set<DeleteObject> objects = new HashSet<>();
        for (String fileName : fileNames) {
            if (!StringUtils.hasText(fileName)) {
                continue;
            }

            objects.add(new DeleteObject(fileName));
        }

        minioClient.removeObjects(RemoveObjectsArgs.builder()
                .bucket(bucketName)
                .objects(objects)
                .build());
    }

    /**
     * 获取文件外链
     * @param bucketName bucket名称
     * @param objectName 文件名称
     * @return url
     */
    @SneakyThrows
    public String getObjectURL(String bucketName, String objectName) {
        GetPresignedObjectUrlArgs build = GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket(bucketName)
                .object(objectName)
//                .expiry(60 * 60 * 24)
                .build();
        return minioClient.getPresignedObjectUrl(build);
    }
}
