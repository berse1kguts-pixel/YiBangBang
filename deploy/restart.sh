#!/bin/bash
# ==============================================================================
# 衣帮帮 · 制衣 MES 后端服务一键启停/平滑重启脚本
# 适用宿主机：192.168.114.100 (Linux)
# ==============================================================================
set -e

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_FILE="$APP_DIR/app.jar"
PID_FILE="$APP_DIR/app.pid"
LOG_FILE="$APP_DIR/app.log"
ENV_FILE="$APP_DIR/.env.prod"

# 加载环境变量
if [ -f "$ENV_FILE" ]; then
    echo "[YBB] 加载环境变量: $ENV_FILE"
    set -a
    source "$ENV_FILE"
    set +a
fi

SERVER_PORT="${SERVER_PORT:-8088}"
JVM_OPTS="${JVM_OPTS:--Xms512m -Xmx1024m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=$APP_DIR/heapdump.hprof}"

echo "=========================================================="
echo "  衣帮帮 · 制衣 MES (ybb-backend) 正在执行部署更新..."
echo "  端口: $SERVER_PORT | 目标JAR: $JAR_FILE"
echo "=========================================================="

# 1. 查找并停止正在运行的旧进程
stop_app() {
    local pid=""
    if [ -f "$PID_FILE" ]; then
        pid=$(cat "$PID_FILE")
    fi
    if [ -z "$pid" ]; then
        pid=$(lsof -t -i:"$SERVER_PORT" 2>/dev/null || true)
    fi

    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
        echo "[YBB] 发现旧进程 PID: $pid，发送优雅停机信号..."
        kill "$pid" 2>/dev/null || true
        for i in {1..30}; do
            if ! kill -0 "$pid" 2>/dev/null; then
                echo "[YBB] 旧进程已正常退出。"
                break
            fi
            sleep 1
        done
        if kill -0 "$pid" 2>/dev/null; then
            echo "[YBB] 超时未退出，强制终止旧进程 PID: $pid"
            kill -9 "$pid" 2>/dev/null || true
        fi
    else
        echo "[YBB] 未发现运行中的旧进程。"
    fi
    rm -f "$PID_FILE"
}

stop_app

# 2. 检查 JAR 文件
if [ ! -f "$JAR_FILE" ]; then
    echo "[ERROR] 未找到可执行 JAR: $JAR_FILE，启动终止！"
    exit 1
fi

# 3. 轮转归档历史日志
if [ -f "$LOG_FILE" ]; then
    mv "$LOG_FILE" "$APP_DIR/app-$(date +%Y%m%d%H%M%S).log" 2>/dev/null || true
fi

# 4. 启动新服务
echo "[YBB] 正在启动新版本服务..."
nohup java $JVM_OPTS \
    -Dfile.encoding=UTF-8 \
    -Dserver.port="$SERVER_PORT" \
    -Dspring.datasource.url="jdbc:mysql://${MYSQL_HOST:-127.0.0.1}:${MYSQL_PORT:-3306}/${MYSQL_DB:-ybb_mes}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true" \
    -Dspring.datasource.username="${MYSQL_USER:-ybb_mes}" \
    -Dspring.datasource.password="${MYSQL_PWD:?缺少 MYSQL_PWD，请在 .env.prod 中配置}" \
    -jar "$JAR_FILE" > "$LOG_FILE" 2>&1 &

NEW_PID=$!
echo "$NEW_PID" > "$PID_FILE"
echo "[YBB] 新进程已启动，PID: $NEW_PID"

# 5. 等待健康探测（最多 45 秒）
echo "[YBB] 正在进行端口健康监听检测..."
SUCCESS=0
for i in {1..45}; do
    if lsof -i:"$SERVER_PORT" 2>/dev/null | grep -q LISTEN; then
        echo "[YBB] 恭喜！端口 $SERVER_PORT 已成功监听，服务健康上线！"
        SUCCESS=1
        break
    fi
    if ! kill -0 "$NEW_PID" 2>/dev/null; then
        echo "[ERROR] 进程启动后异常退出，请查看日志: $LOG_FILE"
        tail -n 50 "$LOG_FILE"
        exit 1
    fi
    sleep 1
    echo -n "."
done

if [ $SUCCESS -eq 0 ]; then
    echo ""
    echo "[WARNING] 端口监听等待超时，请人工排查最新日志: $LOG_FILE"
    tail -n 30 "$LOG_FILE"
fi
