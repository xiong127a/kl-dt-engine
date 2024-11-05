#!/usr/bin/env python
# -*- coding: utf-8 -*-
import commands
import os
import sys
import subprocess
import time

_programName = "engine"  # 自定义程序名称
_programClassName = "com.zb.kl.KlDtEngineApplication"  # java程序main Class
_pythonName = sys.argv[0]  # 获得脚本名称
_workPlace = os.getcwd() + os.sep  # 获得工作目录/当前目录
_pidFileName = "pid"  # 程序pid写入文件


# 介绍脚本使用方法入口
def getProgramHelpIntroduce():
    print "请使用%s help查看，如何使用脚本操作程序" % _pythonName


# 脚本使用说明书
def getProgramHelpCommand():
    print "脚本提供三个命令如下： "
    print "启动程序命令: %s start" % _pythonName
    print "关闭程序命令: %s stop" % _pythonName
    print "重启程序命令: %s restart" % _pythonName


# pid文件是否存在
def pidIsExist():
    return os.path.exists(_workPlace + _pidFileName)


# 开启程序
def startProgram():
    if pidIsExist():
        print "程序正在运行，先执行关闭程序"
        stopProgram()
        
    print "程序开始启动..."
    # 构建完整的命令
    command = (
        #"nohup /opt/apps/jdk1.8.0_101/bin/java -jar -Xms2048m -Xmx2048m -Xdebug -Xnoagent -Djava.compiler=NONE -Xrunjdwp:transport=dt_socket,address=8002,server=y,suspend=n /opt/apps/dolphinscheduler/kl-dt-engine/kl-dt-engine.jar > /dev/null 2>&1 & echo $! > %s &" % (_workPlace + _pidFileName)
        "sh start.sh"
    )

    # 执行命令
    os.system(command)
    print "程序运行成功！"


# 关闭程序
def stopProgram():
    if not pidIsExist():
        print "程序没有运行！"
        os.system("rm -f %s" % _workPlace + _pidFileName)
        getProgramHelpIntroduce()
    else:
        pid = int(commands.getoutput(" cat %s " % (_workPlace + _pidFileName)))
        os.system("kill %s" % pid)
        os.system("rm -f %s" % _workPlace + _pidFileName)
        time.sleep(3)
        print "程序关闭成功！"


if __name__ == "__main__":
    if len(sys.argv) == 2:
        args = sys.argv[1]
    else:
        args = raw_input("Please Enter Your Command: ")

    logPath = _workPlace + "log"

    if not os.path.exists(logPath):
        os.mkdir(logPath)

    if args == "start":
        startProgram()
    elif args == "stop":
        stopProgram()
    elif args == "restart":
        stopProgram()
        startProgram()
    elif args == "help":
        getProgramHelpCommand()
    else:
        getProgramHelpIntroduce()
