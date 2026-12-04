#!/bin/bash
# ==============================================================================
# 衣帮帮 · 制衣 MES 独立常驻开放平台网关 (ybb-open-gateway) 一键启停脚本
# 适用宿主机：192.168.114.100 (Linux) | 监听端口：8089
# ==============================================================================
set -e

GATEWAY_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_FILE="$GATEWAY_DIR/gateway.jar"
PID_FILE="$GATEWAY_DIR/gateway.pid"
LOG_FILE="$GATEWAY_DIR/gateway.log"
ENV_FILE="$GATEWAY_DIR/.env.prod"

if [ -f "$ENV_FILE" ]; then
    echo "[YBB-GATEWAY] 加载环境变量: $ENV_FILE"
    set -a
    source "$ENV_FILE" 2>/dev/null || true
    set +a
fi

SERVER_PORT="${SERVER_PORT:-8089}"
JVM_OPTS="${JVM_OPTS:--Xms256m -Xmx512m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=$GATEWAY_DIR/heapdump.hprof}"

echo "=========================================================="
echo "  衣帮帮 · 独立开放平台网关 (ybb-open-gateway) 部署更新"
echo "  端口: $SERVER_PORT | 目标JAR: $JAR_FILE"
echo "=========================================================="

stop_gateway() {
    local pid=""
    if [ -f "$PID_FILE" ]; then
        pid=$(cat "$PID_FILE")
    fi
    if [ -z "$pid" ]; then
        pid=$(lsof -t -i:"$SERVER_PORT" 2>/dev/null || true)
    fi

    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
        echo "[YBB-GATEWAY] 发现旧进程 PID: $pid，发送优雅停机信号..."
        kill "$pid" 2>/dev/null || true
        for i in {1..20}; do
            if ! kill -0 "$pid" 2>/dev/null; then
                echo "[YBB-GATEWAY] 旧进程已正常退出。"
                break
            fi
            sleep 1
        done
        if kill -0 "$pid" 2>/dev/null; then
            echo "[YBB-GATEWAY] 超时强制终止旧进程 PID: $pid"
            kill -9 "$pid" 2>/dev/null || true
        fi
    fi
    rm -f "$PID_FILE"
}

stop_gateway

if [ ! -f "$JAR_FILE" ]; then
    echo "[ERROR] 未找到可执行 JAR: $JAR_FILE"
    exit 1
fi

if [ -f "$LOG_FILE" ]; then
    mv "$LOG_FILE" "$GATEWAY_DIR/gateway-$(date +%Y%m%d%H%M%S).log" 2>/dev/null || true
fi

nohup java $JVM_OPTS \
    -Dfile.encoding=UTF-8 \
    -Dserver.port="$SERVER_PORT" \
    -Dspring.datasource.url="jdbc:mysql://${MYSQL_HOST:-127.0.0.1}:${MYSQL_PORT:-3306}/${MYSQL_DB:-ybb_mes}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true" \
    -Dspring.datasource.username="${MYSQL_USER:-ybb_mes}" \
    -Dspring.datasource.password="${MYSQL_PWD:?缺少 MYSQL_PWD，请在 .env.prod 中配置}" \
    -jar "$JAR_FILE" > "$LOG_FILE" 2>&1 &

NEW_PID=$!
echo "$NEW_PID" > "$PID_FILE"
echo "[YBB-GATEWAY] 新进程已启动，PID: $NEW_PID"

for i in {1..30}; do
    if lsof -i:"$SERVER_PORT" 2>/dev/null | grep -q LISTEN; then
        echo "[YBB-GATEWAY] 端口 $SERVER_PORT 已监听，开放网关健康上线！"
        exit 0
    fi
    if ! kill -0 "$NEW_PID" 2>/dev/null; then
        echo "[ERROR] 网关启动异常退出，请查看日志: $LOG_FILE"
        tail -n 50 "$LOG_FILE"
        exit 1
    fi
    sleep 1
done

echo "[ERROR] 网关监听超时，请检查日志: $LOG_FILE"
tail -n 50 "$LOG_FILE"
exit 1
