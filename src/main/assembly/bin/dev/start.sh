#!/bin/bash

pid=`ps -ef |grep java|grep kl-dt-engine.jar |awk '{print $2}'`
if [ ! $pid  ]; then
    echo "server is not start"
else 
    kill -9  ${pid}
 
fi
echo "将休眠5秒再重启..." 
sleep 5
rm -rf /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.log
#nohup /opt/apps/jdk-17.0.10/bin/java -jar -Xms2048m -Xmx2048m /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.jar > /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.log 2>&1 &
#不生成启动日志
nohup /opt/apps/jdk-17.0.10/bin/java -jar -Xms2048m -Xmx2048m -Xdebug -Xnoagent -Djava.compiler=NONE -Xrunjdwp:transport=dt_socket,address=*:8002,server=y,suspend=n /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.jar > /dev/null 2>&1 &

# 将PID写入到pid文件中
java_pid=$!
echo "$java_pid" > /opt/apps/dolphinscheduler/kl-dt-engine/pid
echo "Java server started. PID: $java_pid"

JAVA_DEBUG_OPTS=" -Xdebug -Xnoagent -Djava.compiler=NONE -Xrunjdwp:transport=dt_socket,address=8000,server=y,suspend=n "

