#!/bin/bash  
# 启动多节点集群部署的服务

# 集群节点列表
CLUSTER_NODES=("dt-cluster1" "dt-cluster2" "dt-cluster3")

# 遍历集群节点列表  
for NODE in "${CLUSTER_NODES[@]}"; do  
    echo "正在停止节点 $NODE ..."
      
    # 使用SSH连接到节点，并执行stop.sh脚本
    ssh "$NODE" "cd /opt/apps/kl-dt-engine && sh stop.sh"
done  
  
echo "集群停止完成。"