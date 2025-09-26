package com.zb.kl.service;

import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.x.discovery.ServiceDiscovery;
import org.apache.curator.x.discovery.ServiceDiscoveryBuilder;
import org.apache.curator.x.discovery.ServiceInstance;
import org.omg.CORBA.ServiceDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * zk服务注册
 */
@Slf4j
@Component
public class ZookeeperRegisterImpl implements ApplicationRunner {

    @Autowired(required = false)
    private CuratorFramework client;
    @Value("${server.port}")
    private int serverPort;
    @Value("${zookeeper.curator.namespace}")
    private String basePath;
    @Resource
    private YmlPropConfig ymlPropConfig;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if ("edge".equals(ymlPropConfig.getIgniteExecuteModel())){
            log.warn("边缘端模式启动，不用注册zk");
            return;
        }
        //InetAddress address = InetAddress.getLocalHost();
        String ipAddress = NetUtil.getFirstNonLoopbackAddress(true, false);
        if (null == ipAddress) {

          log.error("在排除docker相关的虚拟网卡后，仍未能正确获取到本机IP（V4）地址, 请适用ifconfig等系统工具检查网络！！！");
          System.exit(111);
        }
        log.info("获取本机IP地址={}", ipAddress);
        ServiceInstance<ServiceDetail> instance = ServiceInstance.<ServiceDetail>builder()
                .address(ipAddress)//服务ip地址
                .port(serverPort)//服务端口号
                .name(basePath) //服务的名称
                .build();

        ServiceDiscovery<ServiceDetail> serviceDiscovery = ServiceDiscoveryBuilder.builder(ServiceDetail.class)
                .client(client)
                .basePath(basePath)// 注册中心根路径
                .build();

        //服务注册
        serviceDiscovery.registerService(instance);
        serviceDiscovery.start();
        log.info("zk注册完毕");
    }

}

