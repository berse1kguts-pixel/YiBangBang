// ==============================================================================
// 衣帮帮 · 制衣 MES (YiBangBang MES) 统一 CI/CD 自动化部署流水线
// 支持前后端一体化独立勾选发布，对齐 192.168.114.100 部署体系
// ==============================================================================

pipeline {
    agent any

    tools {
        maven 'Maven-3.8'
        jdk 'JDK17'
        nodejs 'Node-24'
    }

    parameters {
        string(name: 'BRANCH', defaultValue: 'main', description: '代码分支')
        booleanParam(name: 'DEPLOY_BACKEND', defaultValue: true, description: '是否构建并部署后端 (Spring Boot :8088)')
        booleanParam(name: 'DEPLOY_GATEWAY', defaultValue: false, description: '是否构建并部署独立开放平台网关 (ybb-open-gateway :8089)')
        booleanParam(name: 'DEPLOY_FRONTEND', defaultValue: true, description: '是否构建并部署PC管理端前端 (Vue 3 + Vite :18089)')
        booleanParam(name: 'DEPLOY_APP', defaultValue: true, description: '是否构建并部署车间工位移动端 (uni-app H5)')
        booleanParam(name: 'RELOAD_NGINX', defaultValue: false, description: '是否重新分发并热载 Nginx 配置')
        string(name: 'TARGET_HOST', defaultValue: '192.168.114.100', description: '部署目标服务器 IP')
        string(name: 'SSH_PORT', defaultValue: '10122', description: '目标服务器 SSH 端口')
        string(name: 'BACKEND_DIR', defaultValue: '/data/ybb-mes/backend', description: '后端程序部署目录')
        string(name: 'GATEWAY_DIR', defaultValue: '/data/ybb-mes/gateway', description: '开放平台网关部署目录')
        string(name: 'FRONTEND_DIR', defaultValue: '/data/ybb-mes/frontend', description: 'PC管理端前端静态文件目录')
        string(name: 'APP_DIR', defaultValue: '/data/ybb-mes/app', description: '车间工位移动端静态文件目录')
    }

    environment {
        TARGET = "${params.TARGET_HOST}"
        PORT = "${params.SSH_PORT}"
        BACK_DIR = "${params.BACKEND_DIR}"
        GATEWAY_DIR = "${params.GATEWAY_DIR}"
        FRONT_DIR = "${params.FRONTEND_DIR}"
        APP_DIR = "${params.APP_DIR}"
        GIT_URL = 'https://git.tengwangyun.com/sunqi/YiBangBang.git'
    }

    stages {
        stage('检出代码') {
            steps {
                echo "[CI/CD] 正在从 Gitea 拉取分支: ${params.BRANCH} ..."
                git branch: params.BRANCH,
                    credentialsId: 'iot-git',
                    url: env.GIT_URL
            }
        }

        stage('后端构建') {
            when { expression { params.DEPLOY_BACKEND || params.DEPLOY_GATEWAY } }
            steps {
                echo "[CI/CD] 开始编译后端 Maven 模块..."
                dir('ybb-backend') {
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        stage('后端发布') {
            when { expression { params.DEPLOY_BACKEND } }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'iot-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER')]) {
                    echo "[CI/CD] 正在向目标主机 ${TARGET} 推送后端产物..."
                    sh '''
                        set -e
                        JAR_PATH=$(ls ybb-backend/ybb-bootstrap/target/*.jar | grep -v '\\.original$' | head -1)
                        if [ -z "$JAR_PATH" ]; then
                            echo "[ERROR] 未找到打出的后端 jar 包!"
                            exit 1
                        fi

                        # 1. 确保服务器部署目录存在
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "mkdir -p $BACK_DIR"

                        # 2. 传输 jar 文件与重启脚本
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no "$JAR_PATH" "$SSH_USER@$TARGET:$BACK_DIR/app.jar"
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no deploy/restart.sh "$SSH_USER@$TARGET:$BACK_DIR/restart.sh"
                        
                        # 3. 若目标服务器无 .env.prod，则生成一份占位配置（密钥随机生成，数据库密码需手工填写）
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "
                            if [ ! -f $BACK_DIR/.env.prod ]; then
                                cat > $BACK_DIR/.env.prod << EOF
SERVER_PORT=8088
MYSQL_HOST=127.0.0.1
MYSQL_PORT=3306
MYSQL_DB=ybb_mes
MYSQL_USER=ybb_mes
MYSQL_PWD=CHANGE_ME
JWT_SECRET=\$(openssl rand -hex 32)
YBB_CRYPTO_AES_SECRET=\$(openssl rand -hex 32)
JVM_OPTS=\"-Xms512m -Xmx1024m -XX:+HeapDumpOnOutOfMemoryError\"
EOF
                                chmod 600 $BACK_DIR/.env.prod
                            fi
                            chmod +x $BACK_DIR/restart.sh
                        "

                        # 4. 执行重启
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "cd $BACK_DIR && ./restart.sh"
                    '''
                }
            }
        }

        stage('开放网关发布') {
            when { expression { params.DEPLOY_GATEWAY } }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'iot-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER')]) {
                    echo "[CI/CD] 正在向目标主机 ${TARGET} 推送独立开放平台网关 (ybb-open-gateway :8089)..."
                    sh '''
                        set -e
                        GW_JAR=$(ls ybb-backend/ybb-open-gateway/target/*.jar | grep -v '\\.original$' | head -1)
                        if [ -z "$GW_JAR" ]; then
                            echo "[ERROR] 未找到打出的开放网关 jar 包!"
                            exit 1
                        fi

                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "mkdir -p $GATEWAY_DIR"
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no "$GW_JAR" "$SSH_USER@$TARGET:$GATEWAY_DIR/gateway.jar"
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no deploy/restart-gateway.sh "$SSH_USER@$TARGET:$GATEWAY_DIR/restart-gateway.sh"
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no deploy/env/env.gateway.template "$SSH_USER@$TARGET:$GATEWAY_DIR/env.gateway.template"

                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "
                            if [ ! -f $GATEWAY_DIR/.env.prod ] || grep -q 'JVM_OPTS=-Xms' $GATEWAY_DIR/.env.prod 2>/dev/null; then
                                cp $GATEWAY_DIR/env.gateway.template $GATEWAY_DIR/.env.prod
                                chmod 600 $GATEWAY_DIR/.env.prod
                            fi
                            chmod +x $GATEWAY_DIR/restart-gateway.sh
                            cd $GATEWAY_DIR && ./restart-gateway.sh
                        "
                    '''
                }
            }
        }

        stage('前端构建') {
            when { expression { params.DEPLOY_FRONTEND } }
            steps {
                echo "[CI/CD] 开始构建前端 Vue 3 + Vite 工程..."
                dir('ybb-frontend') {
                    sh '''
                        set -e
                        echo "registry=https://registry.npmmirror.com/" > .npmrc
                        npm install --cache /data/jenkins/.npm-cache
                        npm run build
                    '''
                }
            }
        }

        stage('前端发布') {
            when { expression { params.DEPLOY_FRONTEND } }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'iot-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER')]) {
                    echo "[CI/CD] 正在向目标主机 ${TARGET} 推送前端静态资源..."
                    sh '''
                        set -e
                        # 1. 确保目录存在
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "mkdir -p $FRONT_DIR"

                        # 2. 推送静态资源
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no -r ybb-frontend/dist/* "$SSH_USER@$TARGET:$FRONT_DIR/"
                        echo "[CI/CD] 前端资源已成功分发至 $FRONT_DIR"
                    '''
                }
            }
        }

        stage('移动端构建') {
            when { expression { params.DEPLOY_APP } }
            steps {
                echo "[CI/CD] 开始构建车间工位移动端 ybb-app (uni-app H5)..."
                dir('ybb-app') {
                    sh '''
                        set -e
                        echo "registry=https://registry.npmmirror.com/" > .npmrc
                        npm install --cache /data/jenkins/.npm-cache
                        npm run build:h5
                    '''
                }
            }
        }

        stage('移动端发布') {
            when { expression { params.DEPLOY_APP } }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'iot-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER')]) {
                    echo "[CI/CD] 正在向目标主机 ${TARGET} 推送车间移动端静态资源..."
                    sh '''
                        set -e
                        # 1. 确保目录存在
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "mkdir -p $APP_DIR"

                        # 2. 推送移动端 H5 静态资源
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no -r ybb-app/dist/build/h5/* "$SSH_USER@$TARGET:$APP_DIR/"
                        echo "[CI/CD] 车间移动端资源已成功分发至 $APP_DIR"
                    '''
                }
            }
        }

        stage('Nginx 配置与重载') {
            when { expression { params.RELOAD_NGINX } }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'iot-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER')]) {
                    echo "[CI/CD] 正在同步 Nginx 反向代理配置..."
                    sh '''
                        set -e
                        scp -i "$SSH_KEY" -P "$PORT" -o StrictHostKeyChecking=no deploy/nginx/ybb-mes.conf "$SSH_USER@$TARGET:/www/server/panel/vhost/nginx/ybb-mes.conf"
                        ssh -i "$SSH_KEY" -p "$PORT" -o StrictHostKeyChecking=no "$SSH_USER@$TARGET" "nginx -t && nginx -s reload"
                        echo "[CI/CD] Nginx 配置热载成功！"
                    '''
                }
            }
        }
    }

    post {
        success {
            echo "=========================================================="
            echo "  衣帮帮 · 制衣 MES CI/CD 流水线构建与部署成功！"
            echo "  PC管理端前端: http://${params.TARGET_HOST}:18089"
            echo "  工位移动端前端: http://${params.TARGET_HOST}:18090"
            echo "  后端接口基地址: http://${params.TARGET_HOST}:8088/api"
            echo "  OpenAPI 接口文档: http://${params.TARGET_HOST}:8088/doc.html"
            echo "=========================================================="
        }
        failure {
            echo "[ERROR] 衣帮帮 · 制衣 MES CI/CD 流水线执行失败，请检查上方各阶段日志输出。"
        }
    }
}
