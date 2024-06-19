package com.zb.kl.service;

import com.zb.kl.kldtcommons.utils.NetUtil;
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

/**
 * zk服务注册
 */
@Slf4j
@Component
public class ZookeeperRegisterImpl implements ApplicationRunner {

    @Autowired
    private CuratorFramework client;
    @Value("${server.port}")
    private int serverPort;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        //InetAddress address = InetAddress.getLocalHost();
        String ipAddress = NetUtil.getFirstNonLoopbackAddress(true, false);
        log.info("获取本机IP地址={}", ipAddress);
        ServiceInstance<ServiceDetail> instance = ServiceInstance.<ServiceDetail>builder()
                .address(ipAddress)//服务ip地址
                .port(serverPort)//服务端口号
                .name("kl-dt-engine") //服务的名称
                .build();

        ServiceDiscovery<ServiceDetail> serviceDiscovery = ServiceDiscoveryBuilder.builder(ServiceDetail.class)
                .client(client)
                .basePath("kl-dt-engine")// 注册中心根路径
                .build();

        //服务注册
        serviceDiscovery.registerService(instance);
        serviceDiscovery.start();
        log.info("zk注册完毕");
    }

}

