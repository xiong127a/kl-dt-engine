#!/bin/bash

pid=`ps -ef |grep java|grep kl-dt-engine.jar |awk '{print $2}'`
if [ ! $pid  ]; then
    echo "server is not start"
else 
    kill -9  ${pid}
 
fi
rm -rf /opt/apps/kl-dt-engine/kl-dt-engine.log
#nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m /opt/apps/kl-dt-engine/kl-dt-engine.jar >> /opt/apps/kl-dt-engine/kl-dt-engine.log 2>&1 &
#不生成启动日志
nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m /opt/apps/kl-dt-engine/kl-dt-engine.jar > /dev/null 2>&1 &
