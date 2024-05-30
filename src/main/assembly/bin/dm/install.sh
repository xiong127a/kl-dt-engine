#!/bin/bash

# 源服务器和目录
SOURCE_DIR="/opt/apps/dolphinscheduler/kl-dt-engine"

# 目标服务器列表,在dt-cluster1上执行
TARGETS=("dt-cluster2" "dt-cluster3")
TARGET_DIR="/opt/apps/dolphinscheduler"

# 复制目录的函数
copy_dir() {
    local target_server=$1

    # 使用ssh在目标服务器上创建目录
    ssh $target_server "mkdir -p $TARGET_DIR"

    # 递归复制目录,忽略logs目录,可忽略多个目录--exclude=
    rsync -avz --exclude='logs' --exclude='pid' ${SOURCE_DIR} ${target_server}:${TARGET_DIR}

    # 检查命令是否执行成功
    if [ $? -eq 0 ]; then
        echo "Directory copied to $target_server successfully."
    else
        echo "Failed to copy directory to $target_server."
    fi
}

# 遍历目标服务器列表并执行复制操作
for target in "${TARGETS[@]}"; do
    copy_dir $target
done
