#!/bin/bash

pid=`ps -ef |grep java|grep kl-dt-engine.jar |awk '{print $2}'`
if [ ! $pid  ]; then
    echo "server is not start"
else 
    kill -9  ${pid}
 
fi
rm -rf /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.log
#nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.jar >> /opt/apps/kl-dt-engine/kl-dt-engine.log 2>&1 &
#不生成启动日志
nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.jar > /dev/null 2>&1 &

# 将PID写入到pid文件中
java_pid=$!
echo "$java_pid" > /opt/apps/dolphinscheduler/kl-dt-engine/pid
echo "Java server started. PID: $java_pid"