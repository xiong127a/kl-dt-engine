@echo off
setlocal

:: 设置控制台编码为 UTF-8
chcp 65001 >nul

:: 设置脚本所在目录为当前工作目录
set "scriptDir=%~dp0"
cd /d "%scriptDir%"

:: 设置日志文件路径
set "logFile=%scriptDir%start_log.txt"

:: 检查日志文件是否存在，如果不存在则创建
if not exist "%logFile%" (
    echo Log file created: %logFile% > "%logFile%"
) else (
    echo Log file already exists: %logFile% >> "%logFile%"
)

:: D盘创建data目录，用于存xxl-job的sqllite数据库
set "dataDir=C:\MagicAgent\data"
echo Checking directory: %dataDir% >> "%logFile%"
if not exist "%dataDir%" (
    mkdir "%dataDir%"
    if %ERRORLEVEL% NEQ 0 (
        echo Failed to create directory "%dataDir%". Please check permissions. >> "%logFile%"
        exit /b 1
    )
    echo Directory "%dataDir%" created. >> "%logFile%"
) else (
    echo Directory "%dataDir%" already exists. >> "%logFile%"
)

:: 删除日志文件
:: del /f /q ".\kl-dt-engine.log"

:: 设置JAVA_OPTS
set "JAVA_OPTS=-DIGNITE_PERFORMANCE_SUGGESTIONS_DISABLED=true -Djava.net.preferIPv4Stack=true --add-opens=java.base/jdk.internal.access=ALL-UNNAMED --add-opens=java.base/jdk.internal.misc=ALL-UNNAMED --add-opens=java.base/sun.nio.ch=ALL-UNNAMED --add-opens=java.base/sun.util.calendar=ALL-UNNAMED --add-opens=java.management/com.sun.jmx.mbeanserver=ALL-UNNAMED --add-opens=jdk.internal.jvmstat/sun.jvmstat.monitor=ALL-UNNAMED --add-opens=java.base/sun.reflect.generics.reflectiveObjects=ALL-UNNAMED --add-opens=jdk.management/com.sun.management.internal=ALL-UNNAMED --add-opens=java.base/java.io=ALL-UNNAMED --add-opens=java.base/java.nio=ALL-UNNAMED --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.util.concurrent=ALL-UNNAMED --add-opens=java.base/java.util.concurrent.locks=ALL-UNNAMED --add-opens=java.base/java.util.concurrent.atomic=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.lang.invoke=ALL-UNNAMED --add-opens=java.base/java.math=ALL-UNNAMED --add-opens=java.sql/java.sql=ALL-UNNAMED --add-opens=java.base/java.lang.reflect=ALL-UNNAMED --add-opens=java.base/java.time=ALL-UNNAMED --add-opens=java.base/java.text=ALL-UNNAMED --add-opens=java.management/sun.management=ALL-UNNAMED --add-opens java.desktop/java.awt.font=ALL-UNNAMED"

:: 启动Java应用
set "javaPath=%scriptDir%jdk-17.0.13\bin\java.exe"
set "jarFile=%scriptDir%kl-dt-engine.jar"
echo Checking Java path: %javaPath% >> "%logFile%"
if not exist "%javaPath%" (
    echo Java executable not found at "%javaPath%". Please check the path. >> "%logFile%"
    exit /b 1
)
echo Checking JAR file path: %jarFile% >> "%logFile%"
if not exist "%jarFile%" (
    echo JAR file not found at "%jarFile%". Please check the path. >> "%logFile%"
    exit /b 1
)

echo Starting Java application... >> "%logFile%"
"%javaPath%" -Dfile.encoding=UTF-8 -Xms1024m -Xmx1024m -XX:+UseZGC %JAVA_OPTS% -jar "%jarFile%"

endlocal

pause