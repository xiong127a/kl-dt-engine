package com.zb.kl.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteCache;
import org.apache.ignite.Ignition;
import org.apache.ignite.cache.CacheMode;
import org.apache.ignite.cache.CacheRebalanceMode;
import org.apache.ignite.cache.CacheWriteSynchronizationMode;
import org.apache.ignite.cache.PartitionLossPolicy;
import org.apache.ignite.cluster.ClusterState;
import org.apache.ignite.configuration.*;
import org.apache.ignite.events.EventType;
import org.apache.ignite.spi.communication.tcp.TcpCommunicationSpi;
import org.apache.ignite.spi.discovery.zk.ZookeeperDiscoverySpi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * ignite配置类
 */
@Slf4j
@Data
@Configuration
public class IgniteConfig {
    @Resource
    private ObjectMapper objectMapper;
    private IgniteCache<Object, Object> cache;

    @Value("${ignite.workDirectory}")
    private String igniteWorkDir;

    @Value("${ignite.dataRegion.name}")
    private String dataRegionName;
    @Value("${ignite.dataRegion.initialSize}")
    private Long dataRegionInitialSize;
    @Value("${ignite.dataRegion.maxSize}")
    private Long dataRegionMaxSize;
    @Value("${ignite.dataRegion.persistenceEnabled}")
    private Boolean dataRegionPersistenceEnabled;

    @Value("${ignite.zkDiscoverySpi.zkConnectionString}")
    private String zkConnectionString;
    @Value("${ignite.zkDiscoverySpi.zkNamespace}")
    private String zkNamespace;
    @Value("${ignite.zkDiscoverySpi.sessionTimeout}")
    private Long sessionTimeout;
    @Value("${ignite.zkDiscoverySpi.joinTimeout}")
    private Long joinTimeout;
    @Value("${ignite.tcpCommunicationSpi.selectorsCount}")
    private Integer selectorsCount;

    @Value("${ignite.startupMode:}")
    private String startupMode;
    @Value("${ignite.clusterNodes:}")
    private Integer clusterNodes;
    @Value("${ignite.edge.executeModel:}")
    private String executeModel;

    @Value("${ignite.edge.workDirectory:}")
    private String igniteWorkDirEdge;
    @Value("${ignite.edge.zkDiscoverySpi.zkNamespace:}")
    private String zkNamespaceEdge;

    private Ignite ignite;

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @Bean
    public Ignite igniteInstance() throws Exception {
        try {
            log.info("The ignite instance initialize start...");

            if ("edge".equals(executeModel)) {
                Ignite start = Ignition.start(getEdgeIgniteConfiguration());
                this.ignite = start;
                return start;
            }

            // 创建Ignite实例
            Ignite ignite = Ignition.start(getIgniteConfiguration());

            log.info("The ignite instance is initialized[ignite={}].", objectMapper.writeValueAsString(ignite));

            //如果是集群模式
            if (startupMode.equals("Cluster")) {
                while (ignite.cluster().nodes().size() < clusterNodes) {
                    // 假设集群需要3个节点
                    log.info("Waiting for the Ignite cluster to initialize...");
                    Thread.sleep(500);
                }
            }

            //激活集群 当集群内所有节点状态
            if (ignite.cluster().state() != ClusterState.ACTIVE) {
                ignite.cluster().state(ClusterState.ACTIVE);
            }

            //启用自动调整功能，使得Ignite在检测到集群节点集变化时自动更新基线拓扑。
            ignite.cluster().baselineAutoAdjustEnabled(false);
            //启用自动调整功能后，还可设置自动调整的超时时间，该时间决定了Ignite在节点集变化后等待多久来确定是否更新基线拓扑。如果在这段时间内节点集没有进一步变化，Ignite将更新基线拓扑以匹配当前的节点集
//            ignite.cluster().baselineAutoAdjustTimeout(300000);//ms

            // 创建redis缓存
            // ignite.getOrCreateCache(getRedisCacheConfiguration("redisCache"));
            //创建数据库模式BUILDER
            // ignite.getOrCreateCache(getDBCacheConfiguration("BUILDER"));

//        List<String> cacheNames = new ArrayList<>();
//        cacheNames.add("redisCache");
//        cacheNames.add("BUILDER");
//        ignite.resetLostPartitions(cacheNames);

            // 集群初始化完成后，执行后续操作
            log.info("Ignite cluster initialized. Continuing with application initialization...");

            this.ignite = ignite;
            return ignite;
        } catch (Exception e) {
            log.error("Ignite instance initialization failed.", e);
            throw e;
        }
    }

    @PreDestroy
    public void closeIgnite() throws JsonProcessingException {
        log.info("Ignite instance destruction start...[ignite={}].", objectMapper.writeValueAsString(ignite));

        try {
            if (null != ignite) {
                ignite.close();
            }
        } catch (Exception e) {
            log.error("CloseIgnite instance failed.", e);
        }

        log.info("Ignite instance destruction complete[ignite={}].", objectMapper.writeValueAsString(ignite));
    }

    /**
     * 获取Ignite配置
     */
    private IgniteConfiguration getEdgeIgniteConfiguration() {
        // 创建Ignite配置实例
        IgniteConfiguration cfg = new IgniteConfiguration();

        // 使用zk发现SPI实例
        ZookeeperDiscoverySpi zkDiscoverySpi = new ZookeeperDiscoverySpi();
        zkDiscoverySpi.setZkConnectionString(zkConnectionString);
        zkDiscoverySpi.setZkRootPath(zkNamespaceEdge);
        zkDiscoverySpi.setSessionTimeout(sessionTimeout);
        zkDiscoverySpi.setJoinTimeout(joinTimeout);
        cfg.setDiscoverySpi(zkDiscoverySpi);
        //客户端模式
        cfg.setClientMode(true);

        //设置ignite数据存储区域
        cfg.setWorkDirectory(igniteWorkDirEdge);

        //Running Client Nodes Behind NAT
        cfg.setCommunicationSpi(new TcpCommunicationSpi().setForceClientToServerConnections(true));

        /**
         * metricsLogFrequency：单位ms，控制指标被记录到日志中的频率。默认情况下，Ignite每隔一段时间（默认是30秒）
         * 就会记录一次这些指标。如果你发现这些日志输出过于频繁或者不再需要它们，你可以通过将 metricsLogFrequency 设置为0来禁用这些日志输出
         */
        cfg.setMetricsLogFrequency(0);

        /**
         * 在Apache Ignite中，cfg.setPeerClassLoadingEnabled(true); 这行代码的作用是启用Peer Class Loading特性。
         * Peer Class Loading（PCL）是Ignite的一个重要特性，它允许一个节点加载并分发类到集群中的其他节点。当启用PCL时，如果一个节点需要一个类，但它没有在类路径中找到，那么它会请求集群中其他已经加载了该类的节点将类发送过来。这可以避免在所有节点上手动部署相同的类库，简化了开发和运维工作。
         * 但是，PCL也有一些潜在的风险，比如可能会引入不兼容的类版本，或者恶意代码。因此，在生产环境中使用PCL时，需要确保集群内的所有节点都是可信的，并且有适当的控制机制来防止潜在的安全问题
         */
        cfg.setPeerClassLoadingEnabled(true);
        return cfg;
    }

    /**
     * 获取Ignite配置
     */
    private IgniteConfiguration getIgniteConfiguration() {
        // 创建Ignite配置实例
        IgniteConfiguration cfg = new IgniteConfiguration();

        // 配置Ignite实例的名称
        cfg.setIgniteInstanceName("engineInstance");

        // 设置服务器故障检测超时时间，单位ms,该配置决定了系统检测到服务器故障并停止向其发送请求所需的时间
        cfg.setFailureDetectionTimeout(30000);
        // 设置客户端故障检测超时时间，单位ms,客户端故障检测用于监控与服务端的连接状态，此超时时间决定了检测频率
        cfg.setClientFailureDetectionTimeout(50000);

        // 设置为服务器节点
        //cfg.setClientMode(false);
        // 客户端配置下面
        //cfg.setClientMode(true);

        // 使用zk发现SPI实例
        ZookeeperDiscoverySpi zkDiscoverySpi = new ZookeeperDiscoverySpi();
        zkDiscoverySpi.setZkConnectionString(zkConnectionString);
        zkDiscoverySpi.setZkRootPath(zkNamespace);
        zkDiscoverySpi.setSessionTimeout(sessionTimeout);
        zkDiscoverySpi.setJoinTimeout(joinTimeout);
        cfg.setDiscoverySpi(zkDiscoverySpi);

        // 配置TcpCommunicationSpi
        TcpCommunicationSpi tcpCommunicationSpi = new TcpCommunicationSpi();
        // 设置NIO连接器数量,不设置时默认为CPU核数
        if (selectorsCount == null) {
            // 获取CPU核数
            int cpuCores = Runtime.getRuntime().availableProcessors();
            log.info("selectorsCount=null,tcpCommunicationSpi设置为CPU核数{}", cpuCores);
            tcpCommunicationSpi.setSelectorsCount(cpuCores);
        } else {
            log.info("从配置文件中取selectorsCount={}", selectorsCount);
            tcpCommunicationSpi.setSelectorsCount(selectorsCount);
        }
        cfg.setCommunicationSpi(tcpCommunicationSpi);

        // 设置数据存储配置
        DataStorageConfiguration dsCfg = new DataStorageConfiguration()
                .setDataRegionConfigurations(getInMemoryDataRegionConfiguration())
                .setDefaultDataRegionConfiguration(getDataRegionConfiguration());

        // 设置缓存配置
        cfg.setCacheConfiguration(getRedisCacheConfiguration("engineCache"), getInMemoryConfiguration(), getDBCacheConfiguration("BUILDER"));

        //WAL 段的大小设置为了 512MB。然而，如果你不设置 setWalSegmentSize，Ignite 将继续使用默认的 256MB 大小。这个默认值是在 Ignite 的内部配置中设定的
        //dsCfg.setWalSegmentSize(512 * 1024 * 1024);
        //设置WAL模式，FSYNC, LOG_ONLY, BACKGROUND, 和 NONE，默认是FSYNC,这意味着每次事务提交或数据更改时，相关的日志记录都会被同步到磁盘，以确保数据的持久性和一致性
        dsCfg.setWalMode(WALMode.FSYNC);

        //设置ignite数据存储区域
        //cfg.setWorkDirectory("D:\\server\\igniteWorkDir");
        cfg.setWorkDirectory(igniteWorkDir);

        /*.setStoragePath(igniteWorkDir+"\\dateStorage")
        .setWalArchivePath(igniteWorkDir+"\\walArchive");*/
        cfg.setDataStorageConfiguration(dsCfg);

        /**
         * metricsLogFrequency：单位ms，控制指标被记录到日志中的频率。默认情况下，Ignite每隔一段时间（默认是30秒）
         * 就会记录一次这些指标。如果你发现这些日志输出过于频繁或者不再需要它们，你可以通过将 metricsLogFrequency 设置为0来禁用这些日志输出
         */
        cfg.setMetricsLogFrequency(0);

        /**
         * 在Apache Ignite中，cfg.setPeerClassLoadingEnabled(true); 这行代码的作用是启用Peer Class Loading特性。
         * Peer Class Loading（PCL）是Ignite的一个重要特性，它允许一个节点加载并分发类到集群中的其他节点。当启用PCL时，如果一个节点需要一个类，但它没有在类路径中找到，那么它会请求集群中其他已经加载了该类的节点将类发送过来。这可以避免在所有节点上手动部署相同的类库，简化了开发和运维工作。
         * 但是，PCL也有一些潜在的风险，比如可能会引入不兼容的类版本，或者恶意代码。因此，在生产环境中使用PCL时，需要确保集群内的所有节点都是可信的，并且有适当的控制机制来防止潜在的安全问题
         */
        cfg.setPeerClassLoadingEnabled(true);

        // Enable cache events.
        cfg.setIncludeEventTypes(EventType.EVT_CACHE_OBJECT_PUT, EventType.EVT_CACHE_OBJECT_REMOVED);

        return cfg;
    }

    /**
     * 内存设置
     * @return
     */
    private DataRegionConfiguration getDataRegionConfiguration() {
        return new DataRegionConfiguration()
                //数据区域名称
                .setName(dataRegionName)
                //设置内存大小限制，超出此限制的数据将溢出到磁盘,当达到最大大小时，Ignite可能会根据内部淘汰策略（如LRU）来移除旧数据
                .setInitialSize(dataRegionInitialSize) // 设置初始内存1GB,单位byte
                .setMaxSize(dataRegionMaxSize) // 设置最大内存1GB,单位byte
                //设置是否持久化到磁盘（可选）,如果启用，当Ignite关闭时，内存中的数据将被写入磁盘, 再次启动时，这些数据将从磁盘加载回内存
                .setPersistenceEnabled(dataRegionPersistenceEnabled);
    }

    /**
     * 配置非持久化数据区域
     * @return
     */
    private DataRegionConfiguration getInMemoryDataRegionConfiguration() {
        return new DataRegionConfiguration()
                //数据区域名称
                .setName("inMemoryRegion")
                .setInitialSize(50L * 1024 * 1024)  // 50MB初始大小
                .setMaxSize(500L * 1024 * 1024) // 500MB最大大小
                .setPersistenceEnabled(false); // 禁用持久化
    }

    /**
     * 数据库缓存配置
     * @return
     */
    private CacheConfiguration<Object, Object> getDBCacheConfiguration(String cacheName) {
        return new CacheConfiguration<>(cacheName)
                // 设置数据区域名称,指定缓存数据将被存储在该命名的数据区域中。
                .setDataRegionName(dataRegionName)
                //数据库
                .setSqlSchema("BUILDER")
                // 设置缓存模式为分区模式。在这种模式下，数据被分割成多个分区，每个分区可以被存储在不同的节点上。
                .setCacheMode(CacheMode.PARTITIONED)
                .setRebalanceMode(CacheRebalanceMode.NONE)
                // 设置原子性模式，如ATOMIC（原子性）或TRANSACTIONAL（事务性），默认是ATOMIC
                //.setAtomicityMode(CacheAtomicityMode.ATOMIC)
                // 设置缓存备份的数量。这意味着除了主要节点外，还会在另几个节点上存储缓存数据的副本，以提高数据的可靠性,最大为集群数-2。
                .setBackups("Cluster".equals(startupMode) ? 2 : 1)
                // 设置写入同步模式为仅主节点同步。这意味着写入操作只会在缓存的主节点上同步，以提高写入性能。
                .setWriteSynchronizationMode(CacheWriteSynchronizationMode.PRIMARY_SYNC)
                //分区丢失策略：缓存丢失分区的读写尝试都会抛出异常，但是在线分区的读写是正常的。
                .setPartitionLossPolicy(PartitionLossPolicy.READ_ONLY_SAFE);
    }

    /**
     * redis缓存配置（持久化缓存配置）
     * @return
     */
    private CacheConfiguration<Object, Object> getRedisCacheConfiguration(String cacheName) {
        return new CacheConfiguration<>(cacheName)
                // 设置数据区域名称,指定缓存数据将被存储在该命名的数据区域中。
                .setDataRegionName(dataRegionName)
                // 设置缓存模式为分区模式。在这种模式下，数据被分割成多个分区，每个分区可以被存储在不同的节点上。
                .setCacheMode(CacheMode.PARTITIONED)
                // 设置原子性模式，如ATOMIC（原子性）或TRANSACTIONAL（事务性）
                //.setAtomicityMode(CacheAtomicityMode.ATOMIC)
                // 设置缓存备份的数量为1。这意味着除了主要节点外，还会在另一个节点上存储缓存数据的副本，以提高数据的可靠性。
                .setBackups("Cluster".equals(startupMode) ? 2 : 1)
                // 设置写入同步模式为仅主节点同步。这意味着写入操作只会在缓存的主节点上同步，以提高写入性能。
                .setWriteSynchronizationMode(CacheWriteSynchronizationMode.PRIMARY_SYNC);
    }

    /**
     * 缓存配置（非持久化缓存配置）
     * @return
     */
    private CacheConfiguration<Object, Object> getInMemoryConfiguration() {
        return new CacheConfiguration<>("inMemoryCache")
                .setDataRegionName("inMemoryRegion");  // 关联非持久化数据区域
    }

}
