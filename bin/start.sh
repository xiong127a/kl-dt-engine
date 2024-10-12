#!/bin/bash

pid=`ps -ef |grep java|grep kl-dt-engine.jar |awk '{print $2}'`
if [ ! $pid  ]; then
    echo "kl-dt-engine.jar is not start"
else 
    kill -9  ${pid}
 
fi

echo "将休眠3秒再重启..."
sleep 3

#rm -rf ./kl-dt-engine.log
#nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m ./kl-dt-engine.jar >> ./kl-dt-engine.log 2>&1 &
#不生成启动日志
nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m ./kl-dt-engine.jar > /dev/null 2>&1 &

# 将PID写入到pid文件中
java_pid=$!
echo "$java_pid" > ./pid
echo "Java server started. PID: $java_pid"

