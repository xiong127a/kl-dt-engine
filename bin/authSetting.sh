#!/bin/bash  

# 设置免密登陆

# 集群节点列表
CLUSTER_NODES=("dt-cluster1" "dt-cluster2" "dt-cluster3")

# 生成SSH密钥对  
if [ ! -f ~/.ssh/id_rsa ]; then  
    ssh-keygen -t rsa -b 4096 -f ~/.ssh/id_rsa -q -N ''  
    echo "SSH密钥对已生成在~/.ssh/id_rsa和~/.ssh/id_rsa.pub"  
else  
    echo "SSH密钥对已经存在"  
fi  
  
# 获取公钥内容  
PUBKEY=$(cat ~/.ssh/id_rsa.pub)  
  
# 遍历集群节点列表，设置免密登录  
for NODE in "${CLUSTER_NODES[@]}"; do  
    echo "正在设置免密登录到节点 $NODE ..."  
      
    # 使用SSH将公钥复制到远程节点  
    ssh-copy-id -i ~/.ssh/id_rsa.pub "$NODE"  
      
    # 检查复制是否成功  
    if [ $? -eq 0 ]; then  
        echo "免密登录已设置到节点 $NODE"  
    else  
        echo "设置免密登录到节点 $NODE 失败"  
    fi  
done  
  
echo "所有节点的免密登录设置已完成。"