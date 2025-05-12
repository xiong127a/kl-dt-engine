package com.zb.kl.config;

import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.Resource;

@Slf4j
@Configuration
@ConfigurationProperties(prefix = "zookeeper.curator")
@Data
public class ZookeeperConfig {

    /**
     * 集群地址
     */
    private String ip;

    /**
     * 连接超时时间
     */
    private Integer connectionTimeoutMs;
    /**
     * 会话超时时间
     */
    private Integer sessionTimeOut;

    /**
     * 重试机制时间参数
     */
    private Integer sleepMsBetweenRetry;

    /**
     * 重试机制重试次数
     */
    private Integer maxRetries;

    /**
     * 命名空间(父节点名称)
     */
    private String namespace;

    @Resource
    private YmlPropConfig ymlPropConfig;

    /**
     * curator 客户端
     * @return
     * @throws Exception
     */
    @Bean("curatorClient")
    public CuratorFramework curatorClient() throws Exception {
        if ("edge".equals(ymlPropConfig.getIgniteExecuteModel())){
            log.warn("边缘端模式启动，不用注册到zk集群");
            return null;
        }
        // 开启客户端，并连接
        CuratorFramework client = CuratorFrameworkFactory.builder()
                //连接地址  集群用,隔开
                .connectString(ip)
                //连接超时时间,默认15秒
                .connectionTimeoutMs(connectionTimeoutMs)
                //会话超时时间,默认60秒
                .sessionTimeoutMs(sessionTimeOut)
                //设置重试机制
                .retryPolicy(new ExponentialBackoffRetry(sleepMsBetweenRetry, maxRetries))
                //设置命名空间 在操作节点的时候，会以这个为父节点
                .namespace(namespace)
                .build();
        client.start();
        return client;
    }
}

