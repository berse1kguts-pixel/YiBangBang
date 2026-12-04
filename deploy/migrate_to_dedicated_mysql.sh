#!/bin/bash
# 一次性迁移脚本：把 3306 宿主机 MySQL 迁到专用容器 3307
# 运行前先导出密码环境变量（不要写进仓库）：
#   export MYSQL_ROOT_PWD='...' MYSQL_APP_PWD='...' MYSQL_GATEWAY_PWD='...'
set -e

: "${MYSQL_ROOT_PWD:?请先 export MYSQL_ROOT_PWD}"
: "${MYSQL_APP_PWD:?请先 export MYSQL_APP_PWD}"
: "${MYSQL_GATEWAY_PWD:?请先 export MYSQL_GATEWAY_PWD}"

echo "=== 1. 导出当前 3306 宿主机 ybb_mes 数据库全量数据 ==="
mysqldump -h127.0.0.1 -P3306 -uybb_mes -p"$MYSQL_APP_PWD" \
    --default-character-set=utf8mb4 \
    --single-transaction \
    --quick \
    ybb_mes > /data/ybb-mes/dump_ybb_mes.sql

echo "导出完成，SQL 文件大小: $(du -sh /data/ybb-mes/dump_ybb_mes.sql | cut -f1)"

echo "=== 2. 创建并启动 MES 独立专有 MySQL 容器 (端口 3307) ==="
mkdir -p /data/ybb-mes/mysql-data

# 如果已存在旧容器先清理
docker rm -f ybb-mes-mysql 2>/dev/null || true

docker run -d \
  --name ybb-mes-mysql \
  --restart always \
  -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD="$MYSQL_ROOT_PWD" \
  -e MYSQL_DATABASE=ybb_mes \
  -e MYSQL_USER=ybb_mes \
  -e MYSQL_PASSWORD="$MYSQL_APP_PWD" \
  -v /data/ybb-mes/mysql-data:/var/lib/mysql \
  mysql:8.0.38 \
  --character-set-server=utf8mb4 \
  --collation-server=utf8mb4_unicode_ci \
  --lower-case-table-names=1 \
  --max-connections=500

echo "等待专有 MySQL (3307) 就绪..."
for i in {1..30}; do
    if docker exec ybb-mes-mysql mysqladmin ping -h127.0.0.1 -uroot -p"$MYSQL_ROOT_PWD" --silent 2>/dev/null; then
        echo "专有 MySQL (3307) 已成功启动并就绪！"
        break
    fi
    sleep 1
done

echo "=== 3. 导入数据到专有 MySQL (3307) ==="
docker exec -i ybb-mes-mysql mysql -uroot -p"$MYSQL_ROOT_PWD" ybb_mes < /data/ybb-mes/dump_ybb_mes.sql
echo "全量数据导入完成！"

echo "=== 4. 创建专有受限用户 ybb_gateway_user 并授权 ==="
docker exec -i ybb-mes-mysql mysql -uroot -p"$MYSQL_ROOT_PWD" << EOSQL
CREATE USER IF NOT EXISTS 'ybb_gateway_user'@'%' IDENTIFIED BY '${MYSQL_GATEWAY_PWD}';
ALTER USER 'ybb_gateway_user'@'%' IDENTIFIED BY '${MYSQL_GATEWAY_PWD}';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'ybb_gateway_user'@'%';

GRANT SELECT, UPDATE (last_used_time) ON \`ybb_mes\`.\`open_app\` TO 'ybb_gateway_user'@'%';
GRANT SELECT, INSERT ON \`ybb_mes\`.\`open_audit_log\` TO 'ybb_gateway_user'@'%';
GRANT SELECT, INSERT, UPDATE ON \`ybb_mes\`.\`hanger_raw_buffer\` TO 'ybb_gateway_user'@'%';
GRANT SELECT, INSERT, UPDATE ON \`ybb_mes\`.\`kingdee_webhook_buffer\` TO 'ybb_gateway_user'@'%';
FLUSH PRIVILEGES;

SHOW GRANTS FOR 'ybb_gateway_user'@'%';
EOSQL

echo "=== 5. 验证独立库状态 ==="
docker exec -i ybb-mes-mysql mysql -uybb_mes -p"$MYSQL_APP_PWD" ybb_mes -e "SELECT count(*) AS total_tables FROM information_schema.tables WHERE table_schema='ybb_mes';"
docker exec -i ybb-mes-mysql mysql -uybb_gateway_user -p"$MYSQL_GATEWAY_PWD" ybb_mes -e "SELECT count(*) AS open_app_count FROM open_app;"

echo "=== 全部迁移初始化成功！专有 MySQL 运行在 192.168.114.100:3307 ==="
