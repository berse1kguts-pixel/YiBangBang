@echo off
chcp 65001 >nul
title 启动衣帮帮 MES 吊挂数采客户端

echo 正在启动衣帮帮 MES 车间吊挂数采客户端 (TypeScript + Arco Design)...
start "" "release\win-unpacked\ybb-hanger-collector.exe"
exit
